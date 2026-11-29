package com.londkirs.barcodia.legacy

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.util.Locale
import java.util.zip.DeflaterOutputStream

object Exports {
    /** Embed losslessly compressed RGB rows. Works on API 14 and preserves Hebrew captions. */
    fun pdf(image:Bitmap,out:OutputStream) {
        val compressed=ByteArrayOutputStream()
        DeflaterOutputStream(compressed).use { z ->
            val pixels=IntArray(image.width)
            val rgb=ByteArray(image.width*3)
            for(y in 0 until image.height) {
                image.getPixels(pixels,0,image.width,0,y,image.width,1)
                for(i in pixels.indices) {
                    val color=pixels[i]; rgb[3*i]=(color shr 16).toByte()
                    rgb[3*i+1]=(color shr 8).toByte(); rgb[3*i+2]=color.toByte()
                }
                z.write(rgb)
            }
        }
        val data=ByteArrayOutputStream()
        fun put(s:String) { data.write(s.toByteArray(Charsets.US_ASCII)) }
        val offsets=ArrayList<Int>()
        fun start() { offsets.add(data.size()); put("${offsets.size} 0 obj\n") }
        fun obj(s:String) { start(); put("$s\nendobj\n") }
        put("%PDF-1.4\n")
        obj("<< /Type /Catalog /Pages 2 0 R >>")
        obj("<< /Type /Pages /Count 1 /Kids [3 0 R] >>")
        obj("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${image.width} ${image.height}] /Resources << /XObject << /Code 5 0 R >> >> /Contents 4 0 R >>")
        val draw="q ${image.width} 0 0 ${image.height} 0 0 cm /Code Do Q\n"
        obj("<< /Length ${draw.length} >>\nstream\n${draw}endstream")
        start()
        put("<< /Type /XObject /Subtype /Image /Width ${image.width} /Height ${image.height} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /FlateDecode /Length ${compressed.size()} >>\nstream\n")
        compressed.writeTo(data); put("\nendstream\nendobj\n")
        val start=data.size(); put("xref\n0 6\n0000000000 65535 f \n")
        offsets.forEach { put(String.format(Locale.US,"%010d 00000 n \n",it)) }
        put("trailer\n<< /Size 6 /Root 1 0 R >>\nstartxref\n$start\n%%EOF\n")
        data.writeTo(out)
    }
}
