package com.londkirs.barcodia.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/** Camera photos of scanned barcodes, stored privately next to the history (files/scans/<id>.jpg). */
object PhotoStore {
    private fun dir(context: Context) = File(context.filesDir, "scans").apply { mkdirs() }

    fun file(context: Context, id: Long) = File(dir(context), "$id.jpg")

    fun has(context: Context, id: Long) = file(context, id).exists()

    fun save(context: Context, id: Long, bitmap: Bitmap) {
        runCatching {
            val scaled = scaleDown(bitmap, 1400)
            file(context, id).outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        }
    }

    fun load(context: Context, id: Long, maxSide: Int = 1400): Bitmap? = runCatching {
        val f = file(context, id)
        if (!f.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.absolutePath, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
    }.getOrNull()

    fun delete(context: Context, id: Long) {
        runCatching { file(context, id).delete() }
    }

    fun scaleDown(b: Bitmap, maxSide: Int): Bitmap {
        val largest = maxOf(b.width, b.height)
        if (largest <= maxSide) return b
        val s = maxSide.toFloat() / largest
        return Bitmap.createScaledBitmap(b, (b.width * s).toInt().coerceAtLeast(1), (b.height * s).toInt().coerceAtLeast(1), true)
    }
}
