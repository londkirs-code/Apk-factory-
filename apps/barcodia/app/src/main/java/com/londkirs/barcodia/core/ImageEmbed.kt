package com.londkirs.barcodia.core

import android.graphics.Bitmap
import android.os.Build
import java.io.ByteArrayOutputStream

/** Shrinks a picture until it fits inside a QR code as "data:image/…;base64,…". */
object ImageEmbed {
    /** Keeps the QR at a size that phones still scan comfortably. */
    const val MAX_CHARS = 1500

    fun toDataUri(source: Bitmap, maxChars: Int = MAX_CHARS): String? {
        val webp = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        val mime = if (webp) "image/webp" else "image/jpeg"
        for (side in intArrayOf(96, 80, 72, 64, 56, 48, 40, 32, 24)) {
            val scale = side.toFloat() / maxOf(source.width, source.height)
            val w = (source.width * scale).toInt().coerceAtLeast(1)
            val h = (source.height * scale).toInt().coerceAtLeast(1)
            val small = Bitmap.createScaledBitmap(source, w, h, true)
            for (q in intArrayOf(60, 45, 30, 20)) {
                val out = ByteArrayOutputStream()
                @Suppress("DEPRECATION")
                val format = if (webp) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.JPEG
                small.compress(format, q, out)
                val b64 = java.util.Base64.getEncoder().encodeToString(out.toByteArray())
                val uri = "data:$mime;base64,$b64"
                if (uri.length <= maxChars) return uri
            }
        }
        return null
    }
}
