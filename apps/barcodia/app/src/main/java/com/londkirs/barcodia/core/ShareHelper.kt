package com.londkirs.barcodia.core

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.media.MediaScannerConnection
import android.net.Uri
import android.net.wifi.WifiNetworkSuggestion
import android.os.Build
import android.os.Environment
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.print.PrintHelper
import com.londkirs.barcodia.model.HistoryItem
import com.londkirs.barcodia.model.ItemSource
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ShareHelper {

    private fun safeName(base: String): String {
        val cleaned = base.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_').take(40)
        return cleaned.ifEmpty { "barcode" }
    }

    private fun stamp() = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

    fun fileName(base: String, ext: String) = "${safeName(base)}_${stamp()}.$ext"

    private fun cacheFile(context: Context, name: String): File {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        // Keep the share cache small.
        dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000L }?.forEach { it.delete() }
        return File(dir, name)
    }

    private fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, context.packageName + ".files", file)

    private fun launchShare(context: Context, intent: Intent, title: String) {
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val chooser = Intent.createChooser(intent, title)
        if (context !is android.app.Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun toast(context: Context, msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    fun copyText(context: Context, text: String, label: String = "ברקוד") {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        // Android 13+ shows its own confirmation.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) toast(context, "הועתק ללוח")
    }

    fun shareText(context: Context, text: String, subject: String = "") {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (subject.isNotEmpty()) putExtra(Intent.EXTRA_SUBJECT, subject)
        }
        launchShare(context, i, "שיתוף הטקסט")
    }

    private fun pngFile(context: Context, bitmap: Bitmap, base: String): File {
        val f = cacheFile(context, fileName(base, "png"))
        f.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return f
    }

    fun shareImage(context: Context, bitmap: Bitmap, base: String, text: String? = null) {
        val uri = uriFor(context, pngFile(context, bitmap, base))
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            if (text != null) putExtra(Intent.EXTRA_TEXT, text)
            clipData = ClipData.newRawUri("barcode", uri)
        }
        launchShare(context, i, "שיתוף תמונת הברקוד")
    }

    fun shareSvg(context: Context, svg: String, base: String) {
        val f = cacheFile(context, fileName(base, "svg"))
        f.writeText(svg)
        val uri = uriFor(context, f)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "image/svg+xml"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("barcode", uri)
        }
        launchShare(context, i, "שיתוף קובץ וקטורי (SVG)")
    }

    /** One A4 page with the barcode centred and its content printed underneath. */
    fun sharePdf(context: Context, bitmap: Bitmap, base: String, title: String, subtitle: String) {
        val doc = PdfDocument()
        val pageW = 595; val pageH = 842
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)
        val maxW = pageW * 0.7f
        val scale = minOf(maxW / bitmap.width, (pageH * 0.5f) / bitmap.height)
        val dw = bitmap.width * scale; val dh = bitmap.height * scale
        val left = (pageW - dw) / 2f; val top = 140f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { isFilterBitmap = false }
        c.drawBitmap(bitmap, null, android.graphics.RectF(left, top, left + dw, top + dh), p)
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textAlign = Paint.Align.CENTER; textSize = 22f; isFakeBoldText = true }
        c.drawText(title, pageW / 2f, 90f, tp)
        tp.textSize = 12f; tp.isFakeBoldText = false; tp.color = Color.DKGRAY
        subtitle.lineSequence().take(12).forEachIndexed { i, line ->
            c.drawText(line.take(90), pageW / 2f, top + dh + 40f + i * 18f, tp)
        }
        doc.finishPage(page)
        val f = cacheFile(context, fileName(base, "pdf"))
        f.outputStream().use { doc.writeTo(it) }
        doc.close()
        val uri = uriFor(context, f)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("barcode", uri)
        }
        launchShare(context, i, "שיתוף כ־PDF")
    }

    fun copyImage(context: Context, bitmap: Bitmap, base: String) {
        val uri = uriFor(context, pngFile(context, bitmap, base))
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newUri(context.contentResolver, "ברקוד", uri))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) toast(context, "התמונה הועתקה ללוח")
    }

    /** Saves to Pictures/Barcode Offline. Returns true on success. On Android 9 and older the caller must hold storage permission. */
    fun saveToGallery(context: Context, bitmap: Bitmap, base: String): Boolean = runCatching { saveInternal(context, bitmap, base) }.getOrDefault(false)

    private fun saveInternal(context: Context, bitmap: Bitmap, base: String): Boolean {
        val name = fileName(base, "png")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Barcode Offline")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            resolver.openOutputStream(uri)?.use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: return false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            @Suppress("DEPRECATION")
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Barcode Offline").apply { mkdirs() }
            val f = File(dir, name)
            f.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            MediaScannerConnection.scanFile(context, arrayOf(f.absolutePath), arrayOf("image/png"), null)
        }
        return true
    }

    fun print(context: Context, bitmap: Bitmap, jobName: String) {
        runCatching {
            val helper = PrintHelper(context)
            helper.scaleMode = PrintHelper.SCALE_MODE_FIT
            helper.colorMode = PrintHelper.COLOR_MODE_COLOR
            helper.printBitmap(jobName, bitmap)
        }.onFailure { toast(context, "ההדפסה אינה זמינה במכשיר הזה") }
    }

    private fun csvCell(s: String) = "\"" + s.replace("\"", "\"\"") + "\""

    fun exportCsv(context: Context, items: List<HistoryItem>) {
        val df = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val sb = StringBuilder("﻿")
        sb.append("תאריך,מקור,סוג,תוכן,מועדף,הערה\n")
        items.forEach {
            sb.append(csvCell(df.format(Date(it.timestamp)))).append(',')
                .append(csvCell(if (it.source == ItemSource.SCANNED) "נסרק" else "נוצר")).append(',')
                .append(csvCell(it.type.title)).append(',')
                .append(csvCell(it.text)).append(',')
                .append(csvCell(if (it.favorite) "כן" else "")).append(',')
                .append(csvCell(it.note)).append('\n')
        }
        val f = cacheFile(context, fileName("barcode_offline_history", "csv"))
        f.writeText(sb.toString())
        val uri = uriFor(context, f)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("history", uri)
        }
        launchShare(context, i, "ייצוא ההיסטוריה")
    }

    private fun start(context: Context, intent: Intent, failMsg: String = "לא נמצאה אפליקציה מתאימה במכשיר") {
        try {
            if (context !is android.app.Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            toast(context, failMsg)
        } catch (e: SecurityException) {
            toast(context, failMsg)
        }
    }

    fun perform(context: Context, action: ContentAction) {
        when (action) {
            is ContentAction.OpenUrl -> start(context, Intent(Intent.ACTION_VIEW, Uri.parse(action.url)).addCategory(Intent.CATEGORY_BROWSABLE))
            is ContentAction.Dial -> start(context, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(action.number))))
            is ContentAction.Sms -> start(
                context,
                Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(action.number))).putExtra("sms_body", action.body),
            )
            is ContentAction.Email -> start(
                context,
                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                    putExtra(Intent.EXTRA_EMAIL, action.to.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toTypedArray())
                    if (action.subject.isNotEmpty()) putExtra(Intent.EXTRA_SUBJECT, action.subject)
                    if (action.body.isNotEmpty()) putExtra(Intent.EXTRA_TEXT, action.body)
                },
            )
            is ContentAction.AddContact -> start(
                context,
                Intent(ContactsContract.Intents.Insert.ACTION).apply {
                    type = ContactsContract.RawContacts.CONTENT_TYPE
                    putExtra(ContactsContract.Intents.Insert.NAME, action.name)
                    if (action.phone.isNotEmpty()) putExtra(ContactsContract.Intents.Insert.PHONE, action.phone)
                    if (action.email.isNotEmpty()) putExtra(ContactsContract.Intents.Insert.EMAIL, action.email)
                    if (action.org.isNotEmpty()) putExtra(ContactsContract.Intents.Insert.COMPANY, action.org)
                    if (action.title.isNotEmpty()) putExtra(ContactsContract.Intents.Insert.JOB_TITLE, action.title)
                    if (action.address.isNotEmpty()) putExtra(ContactsContract.Intents.Insert.POSTAL, action.address)
                    val notes = listOf(action.note, action.url).filter { it.isNotEmpty() }.joinToString("\n")
                    if (notes.isNotEmpty()) putExtra(ContactsContract.Intents.Insert.NOTES, notes)
                },
            )
            is ContentAction.AddEvent -> start(
                context,
                Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
                    putExtra(CalendarContract.Events.TITLE, action.title)
                    if (action.start > 0) putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, action.start)
                    if (action.end > 0) putExtra(CalendarContract.EXTRA_EVENT_END_TIME, action.end)
                    putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, action.allDay)
                    if (action.location.isNotEmpty()) putExtra(CalendarContract.Events.EVENT_LOCATION, action.location)
                    if (action.description.isNotEmpty()) putExtra(CalendarContract.Events.DESCRIPTION, action.description)
                },
            )
            is ContentAction.OpenMap -> {
                val q = if (action.query.isNotEmpty()) "${action.lat},${action.lon}(${Uri.encode(action.query)})" else "${action.lat},${action.lon}"
                start(context, Intent(Intent.ACTION_VIEW, Uri.parse("geo:${action.lat},${action.lon}?q=$q")), "לא נמצאה אפליקציית מפות במכשיר")
            }
            is ContentAction.WebSearch -> start(
                context,
                Intent(Intent.ACTION_WEB_SEARCH).putExtra(android.app.SearchManager.QUERY, action.query),
                "לא נמצאה אפליקציית חיפוש במכשיר",
            )
            is ContentAction.CopyPassword -> copyText(context, action.password, "סיסמת Wi‑Fi")
            is ContentAction.CopyValue -> copyText(context, action.value)
            is ContentAction.Wifi -> connectWifi(context, action)
        }
    }

    private fun connectWifi(context: Context, a: ContentAction.Wifi) {
        val enc = a.encryption.uppercase()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && enc != "WEP") {
            runCatching {
                val b = WifiNetworkSuggestion.Builder().setSsid(a.ssid).setIsHiddenSsid(a.hidden)
                if (a.password.isNotEmpty() && enc != "NOPASS" && enc.isNotEmpty()) {
                    if (enc.contains("SAE") || enc.contains("WPA3")) b.setWpa3Passphrase(a.password) else b.setWpa2Passphrase(a.password)
                }
                val list = ArrayList<WifiNetworkSuggestion>().apply { add(b.build()) }
                val i = Intent(Settings.ACTION_WIFI_ADD_NETWORKS).putParcelableArrayListExtra(Settings.EXTRA_WIFI_NETWORK_LIST, list)
                start(context, i)
                return
            }
        }
        if (a.password.isNotEmpty()) copyText(context, a.password, "סיסמת Wi‑Fi")
        toast(context, "הסיסמה הועתקה — בחרו את הרשת \"${a.ssid}\" והדביקו אותה")
        start(context, Intent(Settings.ACTION_WIFI_SETTINGS))
    }
}
