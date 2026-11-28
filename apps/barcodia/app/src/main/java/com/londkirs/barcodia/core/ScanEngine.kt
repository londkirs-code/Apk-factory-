package com.londkirs.barcodia.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import androidx.camera.core.ImageProxy
import com.londkirs.barcodia.model.BarcodeType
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
            else formats.map { BarcodeType.toReader(it) }.toSet()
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
        val type = BarcodeType.fromReader(r.format) ?: return@mapNotNull null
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

    fun read(bitmap: Bitmap): List<ScanHit> = runCatching {
        convert(reader.read(bitmap, Rect(0, 0, bitmap.width, bitmap.height), 0))
    }.getOrDefault(emptyList())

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
        }.getOrNull()?.let { b ->
            if (b.config != Bitmap.Config.ARGB_8888) b.copy(Bitmap.Config.ARGB_8888, false) else b
        }
    }
}
