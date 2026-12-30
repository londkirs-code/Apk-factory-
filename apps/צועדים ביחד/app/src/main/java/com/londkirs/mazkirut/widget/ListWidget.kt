package com.londkirs.mazkirut.widget

import android.app.Activity
import android.app.AlertDialog
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.*
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import android.widget.Toast
import com.londkirs.mazkirut.R
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.local.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

private fun Context.config() = getSharedPreferences("list_widgets", Context.MODE_PRIVATE)
private fun Context.widgetIds() = AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this, ListWidget::class.java))
private suspend fun Context.catalog() = checklistCatalog(app.repository.lists.first(), app.repository.tasks.first(), app.database.dailyDao().observe().first())
private const val ID = AppWidgetManager.EXTRA_APPWIDGET_ID
private val lock = Mutex()

class ListWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val result = goAsync()
        context.app.scope.launch { try { refresh(context) } finally { result.finish() } }
    }
    override fun onDeleted(context: Context, ids: IntArray) {
        context.config().edit().apply { for (id in ids) { remove("key$id"); remove("page$id"); remove("fold$id") } }.apply()
    }
    override fun onRestored(context: Context, old: IntArray, new: IntArray) {
        val prefs = context.config()
        prefs.edit().apply { for (i in old.indices) putString("key${new[i]}", prefs.getString("key${old[i]}", null)) }.apply()
    }
    companion object {
        fun pin(context: Context, key: String) {
            val manager = AppWidgetManager.getInstance(context)
            val callback = Intent(context, ListWidgetAction::class.java).setAction("pin")
                .setData(Uri.parse("mazkirut://pin/${UUID.randomUUID()}")).putExtra("key", key)
            val mutable = if (android.os.Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            val accepted = manager.isRequestPinAppWidgetSupported && manager.requestPinAppWidget(
                ComponentName(context, ListWidget::class.java), null,
                PendingIntent.getBroadcast(context, 0, callback, PendingIntent.FLAG_ONE_SHOT or mutable))
            if (!accepted) Toast.makeText(context, "במסך הבית בחרו וידג׳טים ← צועדים ביחד ← רשימה לבחירה", Toast.LENGTH_LONG).show()
        }
        suspend fun refresh(context: Context) = lock.withLock {
            val ids = context.widgetIds()
            if (ids.isEmpty()) return@withLock
            val all = context.catalog().associateBy { it.key }
            val manager = AppWidgetManager.getInstance(context)
            val tones = context.app.database.listColorsDao().assignments().first().associate { it.listKey to it.tone }
            for (id in ids) {
                val prefs = context.config()
                val key = prefs.getString("key$id", null)
                val list = all[key] ?: key?.takeIf { it.startsWith("day/") }?.substringAfter('/')?.toLongOrNull()?.let { day ->
                    SavedChecklist("day/$day", dailyTitle(day), emptyList())
                }
                val views = RemoteViews(context.packageName, R.layout.widget_list)
                if (key != null) views.setInt(R.id.list_widget_root, "setBackgroundResource", listTone(key, tones).shape)
                fun click(action: String, value: String = ""): PendingIntent {
                    val intent = Intent(context, ListWidgetAction::class.java).setAction(action)
                        .setData(Uri.Builder().scheme("mazkirut").authority("widget").appendPath(id.toString())
                            .appendPath(key.orEmpty()).appendPath(action).appendPath(value).build())
                        .putExtra(ID, id).putExtra("key", key).putExtra("value", value)
                    return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                }
                val choose = PendingIntent.getActivity(context, id, Intent(context, ListWidgetPicker::class.java).putExtra(ID, id),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
                val expanded = !prefs.getBoolean("fold$id", false)
                val title = list?.title ?: if (key == null) "בחירת רשימה" else "הרשימה אינה זמינה · בחירה מחדש"
                views.setTextViewText(R.id.list_title, if (list == null) title else "${if (expanded) "▾" else "▸"}  $title")
                views.setOnClickPendingIntent(R.id.list_title, if (list == null) choose else click("fold", expanded.toString()))
                val rows = list?.items.orEmpty()
                val showRows = expanded && rows.isNotEmpty()
                views.setTextViewText(R.id.list_count, if (list == null) "" else "${rows.count { it.done }} מתוך ${rows.size}")
                views.setViewVisibility(R.id.list_items, if (showRows) View.VISIBLE else View.GONE)
                views.setViewVisibility(R.id.list_empty, if (expanded && list != null && rows.isEmpty()) View.VISIBLE else View.GONE)
                if (list != null) {
                    val uri = Uri.Builder().scheme("mazkirut").authority("checklist")
                        .appendPath(id.toString()).appendPath(list.key).build()
                    val adapter = Intent(context, ChecklistService::class.java).setData(uri)
                        .putExtra(ID, id).putExtra("key", list.key)
                    views.setRemoteAdapter(R.id.list_items, adapter)
                    val mark = Intent(context, ListWidgetAction::class.java).setAction("mark").setData(uri)
                        .putExtra(ID, id).putExtra("key", list.key)
                    val mutable = if (android.os.Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
                    views.setPendingIntentTemplate(R.id.list_items, PendingIntent.getBroadcast(
                        context, id, mark, PendingIntent.FLAG_UPDATE_CURRENT or mutable))
                }
                manager.updateAppWidget(id, views)
                if (showRows) manager.notifyAppWidgetViewDataChanged(id, R.id.list_items)
            }
        }
    }
}

class ListWidgetAction : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(ID, -1)
        if (id !in context.widgetIds()) return
        val key = intent.getStringExtra("key") ?: return
        val prefs = context.config()
        val pending = goAsync()
        context.app.scope.launch {
            try {
                lock.withLock {
                    if (intent.action != "pin" && prefs.getString("key$id", null) != key) return@withLock
                    val value = intent.getStringExtra("value").orEmpty()
                    when (intent.action) {
                        "pin" -> prefs.edit().putString("key$id", key).apply()
                        "fold" -> prefs.edit().putBoolean("fold$id", value == "true").apply()
                        "mark" -> {
                            val entryId = value.substringBefore('/').toLongOrNull() ?: return@withLock
                            val done = value.substringAfter('/') == "true"
                            val list = context.catalog().firstOrNull { it.key == key } ?: return@withLock
                            if (list.items.none { it.id == entryId && it.done != done }) return@withLock
                            if (key.startsWith("day/")) context.app.database.dailyDao().setDone(entryId, done)
                            else context.app.repository.setDone(entryId, done)
                        }
                    }
                }
                ListWidget.refresh(context)
            } finally { pending.finish() }
        }
    }
}

class ListWidgetPicker : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val id = intent.getIntExtra(ID, -1)
        if (id !in widgetIds()) { finish(); return }
        scope.launch {
            val lists = catalog()
            AlertDialog.Builder(this@ListWidgetPicker).setTitle("איזו רשימה להציג?")
                .setItems(lists.map { it.title }.toTypedArray()) { _, i ->
                    config().edit().putString("key$id", lists[i].key).putBoolean("fold$id", false).apply()
                    app.scope.launch { ListWidget.refresh(applicationContext) }
                    finish()
                }.setOnCancelListener { finish() }.show()
        }
    }
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}

class ChecklistService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val id = intent.getIntExtra(ID, -1)
        val key = intent.getStringExtra("key")
        return object : RemoteViewsFactory {
            private var rows = emptyList<ChecklistItem>()
            override fun onCreate() = Unit
            override fun onDestroy() { rows = emptyList() }
            override fun onDataSetChanged() {
                rows = if (key == null || config().getString("key$id", null) != key) emptyList()
                else runBlocking(Dispatchers.IO) {
                    catalog().firstOrNull { it.key == key }?.items.orEmpty()
                }
            }
            override fun getCount() = rows.size
            override fun getItemId(position: Int) = rows.getOrNull(position)?.id ?: -1L
            override fun hasStableIds() = true
            override fun getViewTypeCount() = 1
            override fun getLoadingView(): RemoteViews? = null
            override fun getViewAt(position: Int): RemoteViews? {
                val entry = rows.getOrNull(position) ?: return null
                return RemoteViews(packageName, R.layout.widget_check_item).apply {
                    setImageViewResource(R.id.check_mark, if (entry.done) R.drawable.list_done else R.drawable.list_open)
                    val label = android.text.SpannableString(entry.title)
                    if (entry.done) label.setSpan(android.text.style.StrikethroughSpan(), 0, label.length, 33)
                    setTextViewText(R.id.check_text, label)
                    setTextColor(R.id.check_text, getColor(if (entry.done) R.color.widget_sub else R.color.widget_text))
                    setContentDescription(R.id.check_row, "${entry.title}, ${if (entry.done) "ביטול סימון" else "סימון כבוצע"}")
                    setOnClickFillInIntent(R.id.check_row, Intent().putExtra("value", "${entry.id}/${!entry.done}"))
                }
            }
        }
    }
}
