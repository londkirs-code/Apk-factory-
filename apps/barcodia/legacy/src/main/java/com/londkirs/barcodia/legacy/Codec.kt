package com.londkirs.barcodia.legacy

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.content.Context
import android.net.Uri
import com.google.zxing.*
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.common.GlobalHistogramBinarizer

object Codec {
    val writers = listOf(BarcodeFormat.QR_CODE, BarcodeFormat.CODE_128, BarcodeFormat.EAN_13,
        BarcodeFormat.EAN_8, BarcodeFormat.UPC_A, BarcodeFormat.UPC_E, BarcodeFormat.CODE_39,
        BarcodeFormat.CODE_93, BarcodeFormat.CODABAR, BarcodeFormat.ITF, BarcodeFormat.PDF_417,
        BarcodeFormat.DATA_MATRIX, BarcodeFormat.AZTEC)

    fun encode(text: String, format: BarcodeFormat): BitMatrix {
        val square = format in listOf(BarcodeFormat.QR_CODE, BarcodeFormat.AZTEC, BarcodeFormat.DATA_MATRIX)
        val hints = mapOf(EncodeHintType.CHARACTER_SET to "UTF-8")
        return MultiFormatWriter().encode(text, format, 480, if (square) 480 else 180, hints)
    }

    fun bitmap(matrix: BitMatrix): Bitmap {
        val bmp = Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.RGB_565)
        val row = IntArray(matrix.width)
        for (y in 0 until matrix.height) {
            for (x in row.indices) row[x] = if (matrix[x,y]) -0x1000000 else -1
            bmp.setPixels(row, 0, row.size, 0, y, row.size, 1)
        }
        return bmp
    }

    fun decode(source: LuminanceSource, thorough: Boolean): Result? {
        val reader = MultiFormatReader()
        reader.setHints(if (thorough) mapOf(DecodeHintType.TRY_HARDER to true) else emptyMap())
        for (s in listOf(source, source.invert())) {
            try { return reader.decodeWithState(BinaryBitmap(HybridBinarizer(s))) }
            catch (_: ReaderException) { reader.reset() }
            if (thorough) try { return reader.decodeWithState(BinaryBitmap(GlobalHistogramBinarizer(s))) }
            catch (_: ReaderException) { reader.reset() }
        }
        return null
    }

    fun fromPhoto(context: Context, uri: Uri): ScanHit? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        fun read() = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        read()
        require(opts.outWidth > 0 && opts.outHeight > 0)
        opts.inSampleSize = 1
        while (maxOf(opts.outWidth, opts.outHeight) / opts.inSampleSize > 1280) opts.inSampleSize *= 2
        opts.inJustDecodeBounds = false
        opts.inPreferredConfig = Bitmap.Config.RGB_565
        val bmp = read() ?: return null
        val width = bmp.width
        val height = bmp.height
        val pixels = IntArray(width * height)
        try { bmp.getPixels(pixels, 0, width, 0, 0, width, height) } finally { bmp.recycle() }
        val source = RGBLuminanceSource(width,height,pixels)
        if(NativeReader.initialize(context)) NativeReader.decode(source.matrix,width,height,true)?.let { return it }
        decode(source,true)?.let { return ScanHit(it.text,it.barcodeFormat.name) }
        val rotated = IntArray(pixels.size)
        for (y in 0 until height) for (x in 0 until width) rotated[x * height + height - y - 1] = pixels[y * width + x]
        return decode(RGBLuminanceSource(height, width, rotated), true)?.let { ScanHit(it.text,it.barcodeFormat.name) }
    }
}
