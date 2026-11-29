package com.londkirs.barcodia.legacy

import android.content.*
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.*

class ExportProvider : ContentProvider() {
    override fun onCreate() = true
    companion object {
        private const val authority = "com.londkirs.barcodia.legacy.exports"
        fun create(context: Context, suffix: String, write: (FileOutputStream)->Unit): Uri {
            val dir = File(context.cacheDir, "exports")
            dir.mkdirs()
            dir.listFiles()?.filter { it.lastModified() < System.currentTimeMillis()-86400000 }?.forEach { it.delete() }
            val file = File.createTempFile("barcode-", ".$suffix", dir)
            try { file.outputStream().use(write) } catch (e: Exception) { file.delete(); throw e }
            return Uri.Builder().scheme("content").authority(authority).appendPath(file.name).build()
        }
    }
    private fun file(uri: Uri): File {
        val name = uri.lastPathSegment ?: throw FileNotFoundException()
        if (uri.authority != authority || uri.pathSegments.size != 1 || !Regex("barcode-[a-zA-Z0-9-]+[.](png|csv|svg|pdf)").matches(name)) throw FileNotFoundException()
        return File(File(context!!.cacheDir, "exports"), name)
    }
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException()
        return ParcelFileDescriptor.open(file(uri), ParcelFileDescriptor.MODE_READ_ONLY)
    }
    override fun getType(uri: Uri): String = when(file(uri).extension) {
        "csv" -> "text/csv"; "svg" -> "image/svg+xml"; "pdf" -> "application/pdf"; else -> "image/png"
    }
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): MatrixCursor {
        val f = file(uri)
        val columns = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        return MatrixCursor(columns).apply { addRow(columns.map { when(it) { OpenableColumns.DISPLAY_NAME -> f.name; OpenableColumns.SIZE -> f.length(); else -> null } }.toTypedArray()) }
    }
    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?): Int = throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, args: Array<out String>?): Int = throw UnsupportedOperationException()
}
