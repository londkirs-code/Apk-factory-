package com.londkirs.barcodia.legacy

import android.content.Context
import android.os.Build
import java.io.File
import java.security.MessageDigest

data class ScanHit(val text:String, val format:String)
object NativeReader {
    private var loaded = false
    private var attempted = false
    // Enum order matches BarcodeFormat.h in the pinned reader.
    private val formats = listOf("AZTEC","CODABAR","CODE_39","CODE_93","CODE_128","DATA_BAR",
        "DATA_BAR_EXPANDED","DATA_MATRIX","EAN_8","EAN_13","ITF","MAXICODE","PDF_417","QR_CODE",
        "UPC_A","UPC_E","MICRO_QR","RMQR","DX_FILM_EDGE","DATA_BAR_LIMITED")
    @Synchronized fun initialize(c:Context):Boolean {
        if(attempted) return loaded
        attempted=true
        val abi=when(Build.CPU_ABI) {
            "armeabi-v7a","arm64-v8a" -> "armeabi-v7a"
            "x86","x86_64" -> "x86"
            else -> return false
        }
        // The Java decoder also works on CPUs without a matching native binary.
        try {
            val dir=c.getDir("decoder",Context.MODE_PRIVATE)
            val tmp=File.createTempFile("extract-",".tmp",dir)
            try {
                val digest=MessageDigest.getInstance("SHA-256")
                c.assets.open("decoder/$abi/libbarcodia4.so").use { input ->
                    java.security.DigestInputStream(input,digest).use { src -> tmp.outputStream().use { src.copyTo(it) } }
                }
                val name=android.util.Base64.encodeToString(digest.digest(),android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING)
                val lib=File(dir,"reader-$name.so")
                if(!lib.exists()) { check(tmp.setReadOnly()); check(tmp.renameTo(lib) || lib.exists()) }
                System.load(lib.absolutePath)
                loaded=true
            } finally { tmp.delete() }
        } catch (_: Exception) {} catch (_: UnsatisfiedLinkError) {}
        return loaded
    }
    private external fun read(data:ByteArray,width:Int,height:Int,thorough:Boolean):ByteArray?
    fun decode(bytes:ByteArray,width:Int,height:Int,thorough:Boolean):ScanHit? {
        if(!loaded) return null
        val value=read(bytes,width,height,thorough) ?: return null
        val format=formats.getOrNull(value[0].toInt()) ?: return null
        return ScanHit(String(value,1,value.size-1,Charsets.UTF_8),format)
    }
}
