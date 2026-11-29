package com.londkirs.barcodia.legacy

import android.test.ActivityInstrumentationTestCase2
import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import java.io.StringWriter
import com.londkirs.barcodia.core.*
import com.londkirs.barcodia.model.BarcodeType

@Suppress("DEPRECATION")
class LegacyTest: ActivityInstrumentationTestCase2<LegacyActivity>(LegacyActivity::class.java) {
    fun testLaunchAndKeypad() {
        assertEquals("ברקוד אופליין",activity.title)
        sendKeys("2")
        assertEquals("יצירת ברקוד",activity.title)
        sendKeys("BACK 3")
        assertEquals("היסטוריית ברקודים",activity.title)
    }
    fun testOfflineRoundTrip() {
        val c=instrumentation.targetContext
        for((format,value) in listOf(BarcodeFormat.QR_CODE to "ברקוד אופליין",BarcodeFormat.EAN_13 to "5901234123457")) {
            val bmp=Codec.bitmap(Codec.encode(value,format))
            val uri=ExportProvider.create(c,"png") { bmp.compress(Bitmap.CompressFormat.PNG,100,it) }
            assertEquals(value,Codec.fromPhoto(c,uri)?.text)
            bmp.recycle()
        }
    }
    fun testRectangularMicroQrOnOldRuntime() {
        val c=instrumentation.targetContext
        assertTrue("Native Android 4 reader failed to load", NativeReader.initialize(c))
        // ZXing-C++ RMQRDecoderTest.RMQRCodeR7x43M, Apache-2.0, copyright gitlost.
        val rows=listOf(
            "XXXXXXX X X X X X X XXX X X X X X X X X XXX",
            "X     X  X XXX  XXXXX XXX      X X XX   X X",
            "X XXX X X XXX X X X XXXX XXXX X  X XXXXXXXX",
            "X XXX X  XX    XXXXX   XXXXXX   X X   X   X",
            "X XXX X   XX  XXX   XXXXXXX  X X  XX  X X X",
            "X     X XXXXX XXX XXX XXXXX    XXXXXX X   X",
            "XXXXXXX X X X X X X XXX X X X X X X X XXXXX")
        val width=(rows.first().length+8)*4
        val height=(rows.size+8)*4
        val pixels=ByteArray(width*height) { i ->
            val y=i/width/4-4
            val x=i%width/4-4
            if(y in rows.indices && x in rows[y].indices && rows[y][x]=='X') 0 else -1
        }
        val hit=NativeReader.decode(pixels,width,height,true)
        assertEquals("RMQR",hit?.format)
        assertEquals("ABCDEFG",hit?.text)
    }
    fun testEveryWriterAndStyledExports() {
        val c=instrumentation.targetContext
        val style=BarcodeStyle(caption="בדיקת הדפסה")
        assertEquals(13,BarcodeType.creatable.size)
        for(type in BarcodeType.creatable) {
            val payload=BarcodeValidator.prepare(type,type.example)
            val value=assertNotNullText(payload.content,type.title+": "+payload.error)
            val bmp=BarcodeGenerator.render(type,value,style,480)
            assertTrue(type.title,bmp.width>0 && bmp.height>0)
            val xml=BarcodeGenerator.toSvg(type,value,style)
            assertTrue(xml.contains("<svg") && xml.contains("בדיקת הדפסה"))
            if(type==BarcodeType.QR_CODE) {
                val out=java.io.ByteArrayOutputStream()
                Exports.pdf(bmp,out)
                assertTrue(out.toByteArray().copyOfRange(0,5).toString(Charsets.US_ASCII)=="%PDF-")
                val uri=ExportProvider.create(c,"png") { bmp.compress(Bitmap.CompressFormat.PNG,100,it) }
                assertEquals(value,Codec.fromPhoto(c,uri)?.text)
            }
            bmp.recycle()
        }
        assertEquals("5901234123457",BarcodeValidator.prepare(BarcodeType.EAN_13,"590123412345").content)
    }
    private fun assertNotNullText(v:String?,message:String):String {
        assertNotNull(message,v)
        return v!!
    }
    fun testCameraCanReopenAfterNavigation() {
        if(android.hardware.Camera.getNumberOfCameras()==0) return
        activity
        sendKeys("1")
        instrumentation.waitForIdleSync()
        assertEquals("סריקת ברקוד", activity.title)
        sendKeys("BACK 1")
        instrumentation.waitForIdleSync()
        assertEquals("סריקת ברקוד",activity.title)
    }
    fun testHistoryExportAndReopen() {
        val c=instrumentation.targetContext
        val db=Records(c)
        val e=db.add("שלום, \"עולם\"","QR_CODE",true).copy(fav=true,note="בדיקה")
        db.update(e); db.close()
        val next=Records(c)
        assertEquals(e,next.get(e.id))
        assertTrue(next.entries("בדיקה",true).contains(e))
        val out=StringWriter()
        next.export(out,setOf(e.id))
        assertTrue(out.toString().contains("\"\"עולם\"\""))
        next.remove(e.id); assertNull(next.get(e.id)); next.close()
    }
}
