package com.londkirs.barcodia.legacy

import android.content.Context
import android.graphics.*
import android.net.Uri
import java.io.File

object Photos {
    private fun file(c:Context,id:Long)=File(c.getDir("scan-photos",Context.MODE_PRIVATE),"$id.jpg")
    fun get(c:Context,id:Long):Bitmap? {
        val f=file(c,id)
        return if(f.isFile) BitmapFactory.decodeFile(f.path) else null
    }
    fun delete(c:Context,id:Long) { file(c,id).delete() }
    private fun save(c:Context,id:Long,write:(java.io.OutputStream)->Boolean) {
        val dst=file(c,id)
        val tmp=File.createTempFile("scan-", ".jpg", dst.parentFile)
        try { if(tmp.outputStream().use(write)) check(tmp.renameTo(dst)) } finally { tmp.delete() }
    }
    fun camera(c:Context,id:Long,data:ByteArray,width:Int,height:Int) {
        runCatching { save(c,id) { YuvImage(data,ImageFormat.NV21,width,height,null).compressToJpeg(Rect(0,0,width,height),65,it) } }
    }
    fun fromUri(c:Context,id:Long,uri:Uri) {
        runCatching {
            val opt=BitmapFactory.Options().apply { inJustDecodeBounds=true }
            fun read()=c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it,null,opt) }
            read(); require(opt.outWidth>0); opt.inSampleSize=1
            while(maxOf(opt.outWidth,opt.outHeight)/opt.inSampleSize>640) opt.inSampleSize*=2
            opt.inJustDecodeBounds=false
            val bmp=requireNotNull(read())
            try { save(c,id) { bmp.compress(Bitmap.CompressFormat.JPEG,75,it) } } finally { bmp.recycle() }
        }
    }
}
