package com.londkirs.mazkirut.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.ui.MainActivity
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.system.exitProcess

/**
 * One backup file with everything: tasks, lists, habits, projects, drawer, settings and photos.
 * Restoring replaces what is on the phone and restarts the app.
 */
object Backup {
    private const val DB = "mazkirut.db"
    private const val PREFS = "settings.xml"

    fun export(context: Context, target: Uri) {
        val app = context.app
        app.database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
        context.contentResolver.openOutputStream(target)?.use { raw ->
            ZipOutputStream(raw).use { zip ->
                fun put(name: String, file: File) {
                    if (!file.exists()) return
                    zip.putNextEntry(ZipEntry(name))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
                put("db/$DB", context.getDatabasePath(DB))
                put("prefs/$PREFS", File(context.applicationInfo.dataDir, "shared_prefs/$PREFS"))
                File(context.filesDir, "images").listFiles()?.forEach { put("images/${it.name}", it) }
            }
        } ?: error("cannot write")
    }

    /** Checks the file, then replaces the data and restarts. Throws if the file is not a backup. */
    fun restore(context: Context, source: Uri) {
        val tmp = File(context.cacheDir, "restore").apply { deleteRecursively(); mkdirs() }
        var hasDb = false
        context.contentResolver.openInputStream(source)?.use { raw ->
            ZipInputStream(raw).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    val name = e.name
                    // Only the files a backup contains; nothing else, no paths outside.
                    val ok = name == "db/$DB" || name == "prefs/$PREFS" ||
                        (name.startsWith("images/") && name.count { it == '/' } == 1 && !name.contains(".."))
                    if (!ok || e.isDirectory) continue
                    val out = File(tmp, name).apply { parentFile?.mkdirs() }
                    out.outputStream().use { zip.copyTo(it) }
                    if (name == "db/$DB") hasDb = true
                }
            }
        } ?: error("cannot read")
        if (!hasDb) error("not a backup")

        context.app.database.close()
        val dbFile = context.getDatabasePath(DB)
        File(dbFile.path + "-wal").delete()
        File(dbFile.path + "-shm").delete()
        File(tmp, "db/$DB").copyTo(dbFile, overwrite = true)
        File(tmp, "prefs/$PREFS").takeIf { it.exists() }?.copyTo(File(context.applicationInfo.dataDir, "shared_prefs/$PREFS"), overwrite = true)
        val images = File(context.filesDir, "images").apply { deleteRecursively(); mkdirs() }
        File(tmp, "images").listFiles()?.forEach { it.copyTo(File(images, it.name), overwrite = true) }
        tmp.deleteRecursively()

        context.startActivity(
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        exitProcess(0)
    }
}
