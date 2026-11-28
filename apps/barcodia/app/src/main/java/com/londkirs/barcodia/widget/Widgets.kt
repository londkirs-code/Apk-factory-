package com.londkirs.barcodia.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.londkirs.barcodia.MainActivity
import com.londkirs.barcodia.R
import com.londkirs.barcodia.core.BarcodeGenerator
import com.londkirs.barcodia.core.BarcodeStyle
import com.londkirs.barcodia.core.ContentParser
import com.londkirs.barcodia.model.BarcodeType
import com.londkirs.barcodia.model.HistoryItem
import com.londkirs.barcodia.model.ItemSource
import org.json.JSONArray
import java.io.File

internal fun appIntent(context: Context, action: String, request: Int, extraId: Long = -1L): PendingIntent {
    val i = Intent(context, MainActivity::class.java)
        .setAction(action)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    if (extraId > 0) i.putExtra(MainActivity.EXTRA_ITEM_ID, extraId)
    return PendingIntent.getActivity(context, request, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}

/** Home-screen widget: one big "scan" button plus scan-from-image, create and history. */
class QuickActionsWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { runCatching { manager.updateAppWidget(it, build(context)) } }
    }

    companion object {
        fun build(context: Context): RemoteViews = RemoteViews(context.packageName, R.layout.widget_quick).apply {
            setOnClickPendingIntent(R.id.w_scan, appIntent(context, MainActivity.ACTION_SCAN, 11))
            setOnClickPendingIntent(R.id.w_gallery, appIntent(context, MainActivity.ACTION_SCAN_IMAGE, 12))
            setOnClickPendingIntent(R.id.w_create, appIntent(context, MainActivity.ACTION_CREATE, 13))
            setOnClickPendingIntent(R.id.w_history, appIntent(context, MainActivity.ACTION_HISTORY, 14))
        }
    }
}

/**
 * Home-screen widget that shows a barcode ready to be scanned — the latest favorite,
 * or otherwise the latest code created in the app (e.g. a Wi‑Fi QR for guests).
 */
class FavoriteCodeWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        Thread {
            try {
                val views = build(context)
                ids.forEach { id -> runCatching { manager.updateAppWidget(id, views) }.onFailure { Log.e("BarcodeOffline", "widget update failed", it) } }
            } catch (e: Throwable) {
                Log.e("BarcodeOffline", "favorite widget failed", e)
            } finally {
                pending.finish()
            }
        }.start()
    }

    companion object {
        private fun pick(context: Context): HistoryItem? = runCatching {
            val f = File(context.filesDir, "history.json")
            if (!f.exists()) return null
            val arr = JSONArray(f.readText())
            val items = (0 until arr.length()).mapNotNull { HistoryItem.fromJson(arr.getJSONObject(it)) }
                .sortedByDescending { it.timestamp }
            items.firstOrNull { it.favorite } ?: items.firstOrNull { it.source == ItemSource.CREATED }
        }.getOrNull()

        fun build(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_favorite)
            val item = pick(context)
            if (item == null) {
                views.setViewVisibility(R.id.w_code, View.GONE)
                views.setViewVisibility(R.id.w_label, View.GONE)
                views.setViewVisibility(R.id.w_empty, View.VISIBLE)
                views.setOnClickPendingIntent(R.id.w_fav_root, appIntent(context, MainActivity.ACTION_CREATE, 21))
                return views
            }
            val type = if (item.type.canCreate) item.type else BarcodeType.QR_CODE
            // Widgets travel to the launcher over Binder (≈1 MB limit): keep the picture small and 16-bit.
            val bmp = runCatching {
                val full = BarcodeGenerator.render(type, item.text, BarcodeStyle(margin = 2, showText = true), 340)
                val small = if (full.width > 360) android.graphics.Bitmap.createScaledBitmap(full, 360, (full.height * 360f / full.width).toInt(), false) else full
                small.copy(android.graphics.Bitmap.Config.RGB_565, false)
            }.getOrNull()
            if (bmp != null) {
                views.setImageViewBitmap(R.id.w_code, bmp)
                views.setContentDescription(R.id.w_code, "ברקוד ${type.hebName}")
            }
            val label = item.note.ifBlank { ContentParser.parse(item.text, item.type).headline.ifBlank { item.text } }
            views.setTextViewText(R.id.w_label, (if (item.favorite) "★ " else "") + label)
            views.setViewVisibility(R.id.w_code, View.VISIBLE)
            views.setViewVisibility(R.id.w_label, View.VISIBLE)
            views.setViewVisibility(R.id.w_empty, View.GONE)
            views.setOnClickPendingIntent(R.id.w_fav_root, appIntent(context, MainActivity.ACTION_SHOW_CODE, 22, item.id))
            return views
        }
    }
}

/** 1×1 home-screen widget: a single scan button that opens the camera. */
class ScanIconWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { id ->
            runCatching {
                val v = RemoteViews(context.packageName, R.layout.widget_scan_icon)
                v.setOnClickPendingIntent(R.id.w_icon_root, appIntent(context, MainActivity.ACTION_SCAN, 41))
                manager.updateAppWidget(id, v)
            }
        }
    }
}

object WidgetUpdater {
    /** Refreshes the favorite-code widgets after the history changed. Safe to call from any thread. */
    fun updateAll(context: Context) {
        try {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, FavoriteCodeWidget::class.java))
            if (ids.isEmpty()) return
            val views = FavoriteCodeWidget.build(context)
            ids.forEach { manager.updateAppWidget(it, views) }
        } catch (e: Throwable) {
            Log.e("BarcodeOffline", "favorite widget refresh failed", e)
        }
    }

    fun canPin(context: Context): Boolean = AppWidgetManager.getInstance(context)?.isRequestPinAppWidgetSupported == true

    enum class Kind { QUICK, FAVORITE, ICON }

    /** Asks the launcher to place the widget on the home screen (Android 8+, supported launchers). */
    fun requestPin(context: Context, kind: Kind): Boolean = runCatching { pin(context, kind) }.getOrDefault(false)

    private fun pin(context: Context, kind: Kind): Boolean {
        val manager = AppWidgetManager.getInstance(context) ?: return false
        if (!manager.isRequestPinAppWidgetSupported) return false
        val cls = when (kind) {
            Kind.QUICK -> QuickActionsWidget::class.java
            Kind.FAVORITE -> FavoriteCodeWidget::class.java
            Kind.ICON -> ScanIconWidget::class.java
        }
        return manager.requestPinAppWidget(ComponentName(context, cls), null, null)
    }

    /** Adds a home-screen shortcut icon that opens the scanner directly. */
    fun requestScanShortcut(context: Context): Boolean = runCatching { pinShortcut(context) }.getOrDefault(false)

    private fun pinShortcut(context: Context): Boolean {
        if (!androidx.core.content.pm.ShortcutManagerCompat.isRequestPinShortcutSupported(context)) return false
        val intent = Intent(context, MainActivity::class.java).setAction(MainActivity.ACTION_SCAN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val info = androidx.core.content.pm.ShortcutInfoCompat.Builder(context, "pinned_scan")
            .setShortLabel(context.getString(R.string.w_scan))
            .setLongLabel(context.getString(R.string.tile_scan))
            .setIcon(androidx.core.graphics.drawable.IconCompat.createWithResource(context, R.mipmap.ic_scan_shortcut))
            .setIntent(intent)
            .build()
        return androidx.core.content.pm.ShortcutManagerCompat.requestPinShortcut(context, info, null)
    }
}
