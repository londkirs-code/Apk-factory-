package com.londkirs.barcodia.legacy

import android.annotation.TargetApi
import android.app.Activity
import android.content.Context
import android.os.*
import android.print.*
import com.google.zxing.common.BitMatrix
import java.io.FileOutputStream

@TargetApi(19)
object KitKatPrint {
    fun print(activity: Activity, matrix:BitMatrix) {
        val manager=activity.getSystemService(Context.PRINT_SERVICE) as PrintManager
        manager.print("ברקוד",object:PrintDocumentAdapter() {
            override fun onLayout(old:PrintAttributes?,new:PrintAttributes?,signal:CancellationSignal,
                                  result:LayoutResultCallback,extras:Bundle?) {
                if(signal.isCanceled) result.onLayoutCancelled()
                else result.onLayoutFinished(PrintDocumentInfo.Builder("barcode.pdf").setPageCount(1)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT).build(),old!=new)
            }
            override fun onWrite(pages:Array<out PageRange>,destination:ParcelFileDescriptor,signal:CancellationSignal,
                                 result:WriteResultCallback) {
                if(signal.isCanceled) { result.onWriteCancelled(); return }
                runCatching { FileOutputStream(destination.fileDescriptor).use { Exports.pdf(matrix,it) } }
                    .onSuccess { result.onWriteFinished(arrayOf(PageRange(0,0))) }
                    .onFailure { result.onWriteFailed("כתיבת הקובץ נכשלה") }
            }
        },null)
    }
}
