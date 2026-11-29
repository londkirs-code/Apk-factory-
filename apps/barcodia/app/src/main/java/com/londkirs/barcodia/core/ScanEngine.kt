package com.londkirs.barcodia.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import androidx.camera.core.ImageProxy
import com.londkirs.barcodia.model.ReaderFormats
import com.londkirs.barcodia.model.BarcodeType
import android.util.Log
import zxingcpp.BarcodeReader

/** A decoded barcode, independent of the native library types. */
data class ScanHit(
    val type: BarcodeType,
    val text: String,
    val ecLevel: String,
    val byteCount: Int,
    val isBinary: Boolean,
)

/** Thin wrapper around zxing-cpp (fully on-device, no network). */
class ScanEngine(formats: Set<BarcodeType>, tryHarder: Boolean, forImages: Boolean = false) {

    private val reader = BarcodeReader(
        BarcodeReader.Options().apply {
            this.formats = if (formats.size >= BarcodeType.entries.size) emptySet()
            else formats.map { ReaderFormats.toReader(it) }.toSet()
            this.tryHarder = tryHarder || forImages
            this.tryRotate = true
            this.tryInvert = tryHarder || forImages
            this.tryDownscale = true
            // Linear codes must be confirmed on several scan lines — the main guard against "seeing" barcodes in textures.
            this.minLineCount = if (forImages || tryHarder) 2 else 3
            this.maxNumberOfSymbols = if (forImages) 16 else 4
        },
    )

    private fun convert(results: List<BarcodeReader.Result>): List<ScanHit> = results.mapNotNull { r ->
        val type = ReaderFormats.fromReader(r.format) ?: return@mapNotNull null
        val bytes = r.bytes
        val text = r.text ?: (bytes?.let { String(it, Charsets.ISO_8859_1) } ?: "")
        if (text.isEmpty()) return@mapNotNull null
        if (!plausible(type, text)) return@mapNotNull null
        ScanHit(
            type = type,
            text = text,
            ecLevel = r.ecLevel.orEmpty(),
            byteCount = bytes?.size ?: text.length,
            isBinary = r.contentType == BarcodeReader.ContentType.BINARY,
        )
    }.distinctBy { it.type to it.text }

    fun read(image: ImageProxy): List<ScanHit> = runCatching { convert(reader.read(image)) }.getOrDefault(emptyList())

    fun read(bitmap: Bitmap): List<ScanHit> = try {
        convert(reader.read(bitmap, Rect(0, 0, bitmap.width, bitmap.height), 0))
    } catch (e: Throwable) {
        Log.e(TAG, "zxing-cpp bitmap decode failed", e)
        emptyList()
    }

    /** Rejects typical false positives: very short reads of permissive linear symbologies. */
    private fun plausible(type: BarcodeType, text: String): Boolean = when (type) {
        BarcodeType.ITF -> text.length >= 6 && text.length % 2 == 0
        BarcodeType.CODABAR -> text.trim('A', 'B', 'C', 'D', 'a', 'b', 'c', 'd').length >= 4
        BarcodeType.CODE_39, BarcodeType.CODE_93 -> text.length >= 3
        BarcodeType.CODE_128 -> text.length >= 2
        BarcodeType.DX_FILM_EDGE -> text.length >= 3
        else -> true
    }

    companion object {
        private const val TAG = "BarcodeOffline"

        private fun zxingFormat(t: BarcodeType): com.google.zxing.BarcodeFormat? = t.writeFormat ?: when (t) {
            BarcodeType.DATA_BAR -> com.google.zxing.BarcodeFormat.RSS_14
            BarcodeType.DATA_BAR_EXPANDED -> com.google.zxing.BarcodeFormat.RSS_EXPANDED
            BarcodeType.MAXICODE -> com.google.zxing.BarcodeFormat.MAXICODE
            else -> null
        }

        private fun fromZxing(f: com.google.zxing.BarcodeFormat): BarcodeType? = when (f) {
            com.google.zxing.BarcodeFormat.RSS_14 -> BarcodeType.DATA_BAR
            com.google.zxing.BarcodeFormat.RSS_EXPANDED -> BarcodeType.DATA_BAR_EXPANDED
            com.google.zxing.BarcodeFormat.MAXICODE -> BarcodeType.MAXICODE
            else -> BarcodeType.entries.firstOrNull { it.writeFormat == f }
        }

        /** Second, pure-Java engine (ZXing) — used when the native engine finds nothing in a picture. */
        private fun readWithZxing(bmp: Bitmap, formats: Set<BarcodeType>): List<ScanHit> {
            val w = bmp.width; val h = bmp.height
            val px = IntArray(w * h)
            bmp.getPixels(px, 0, w, 0, 0, w, h)
            val source = com.google.zxing.RGBLuminanceSource(w, h, px)
            val hints = mapOf(
                com.google.zxing.DecodeHintType.TRY_HARDER to true,
                com.google.zxing.DecodeHintType.POSSIBLE_FORMATS to formats.mapNotNull { zxingFormat(it) },
            )
            val reader = com.google.zxing.multi.GenericMultipleBarcodeReader(com.google.zxing.MultiFormatReader())
            val sources = listOf(source, source.invert())
            for (src in sources) {
                for (binarizer in listOf(com.google.zxing.common.HybridBinarizer(src), com.google.zxing.common.GlobalHistogramBinarizer(src))) {
                    val results = try {
                        reader.decodeMultiple(com.google.zxing.BinaryBitmap(binarizer), hints)
                    } catch (e: com.google.zxing.NotFoundException) {
                        null
                    } catch (e: Throwable) {
                        Log.w(TAG, "ZXing fallback error", e); null
                    }
                    val hits = results.orEmpty().mapNotNull { r ->
                        val type = fromZxing(r.barcodeFormat) ?: return@mapNotNull null
                        if (r.text.isNullOrEmpty()) null
                        else ScanHit(type, r.text, "", r.rawBytes?.size ?: r.text.length, false)
                    }.distinctBy { it.type to it.text }
                    if (hits.isNotEmpty()) return hits
                }
            }
            return emptyList()
        }

        private fun rotate(b: Bitmap, deg: Float): Bitmap {
            val m = android.graphics.Matrix().apply { postRotate(deg) }
            return Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
        }

        /**
         * Scans a picture as thoroughly as possible: native engine first (with the user's formats, then all formats),
         * at full and reduced size, then the ZXing Java engine, including rotated copies.
         */
        fun scanPicture(bitmap: Bitmap, preferred: Set<BarcodeType>): List<ScanHit> {
            val all = BarcodeType.entries.toSet()
            val sizes = buildList {
                add(bitmap)
                if (maxOf(bitmap.width, bitmap.height) > 1200) add(PhotoStore.scaleDown(bitmap, 1200))
                if (maxOf(bitmap.width, bitmap.height) > 700) add(PhotoStore.scaleDown(bitmap, 700))
            }
            for (formats in listOf(preferred, all).distinct()) {
                val engine = ScanEngine(formats, tryHarder = true, forImages = true)
                for (b in sizes) {
                    val hits = engine.read(b)
                    if (hits.isNotEmpty()) { Log.i(TAG, "picture: native hit ${hits.size} at ${b.width}x${b.height}"); return hits }
                }
            }
            for (b in sizes) {
                val hits = readWithZxing(b, all)
                if (hits.isNotEmpty()) { Log.i(TAG, "picture: zxing hit at ${b.width}x${b.height}"); return hits }
            }
            val small = sizes.last()
            for (deg in floatArrayOf(90f, 45f)) {
                val hits = readWithZxing(rotate(small, deg), all)
                if (hits.isNotEmpty()) return hits
            }
            Log.i(TAG, "picture: nothing found (${bitmap.width}x${bitmap.height}, config=${bitmap.config})")
            return emptyList()
        }

        /** Decodes an image Uri into a reasonably sized, software ARGB bitmap suitable for scanning. */
        fun loadBitmap(context: Context, uri: Uri, maxSide: Int = 2400): Bitmap? = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width; val h = info.size.height
                    val largest = maxOf(w, h)
                    if (largest > maxSide) {
                        val s = maxSide.toFloat() / largest
                        decoder.setTargetSize((w * s).toInt().coerceAtLeast(1), (h * s).toInt().coerceAtLeast(1))
                    }
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxSide) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample; inPreferredConfig = Bitmap.Config.ARGB_8888 }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            }
        }.onFailure { Log.e(TAG, "could not decode picture $uri", it) }.getOrNull()?.let { b ->
            if (b.config != Bitmap.Config.ARGB_8888) b.copy(Bitmap.Config.ARGB_8888, false) else b
        }
    }
}

