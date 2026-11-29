package com.londkirs.barcodia.legacy

import android.test.ActivityInstrumentationTestCase2
import android.graphics.Bitmap
import com.google.zxing.BarcodeFormat
import java.io.StringWriter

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
