package com.londkirs.mazkirut.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.londkirs.mazkirut.R
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.AppSettings
import com.londkirs.mazkirut.data.model.Priority
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.ui.CaptureActivity
import com.londkirs.mazkirut.ui.MainActivity
import com.londkirs.mazkirut.util.DayClock
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.TaskEmoji
import com.londkirs.mazkirut.util.WidgetPicks
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Draws the four home-screen widgets from the current tasks and settings. */
object Widgets {
    private const val QUIET_MINUTES = 60

    fun refreshAll(context: Context, tasks: List<Task>, settings: AppSettings) {
        val manager = AppWidgetManager.getInstance(context)
        val today = DayClock.logicalToday(LocalDateTime.now(), settings.dayEndsHour).toEpochDay()
        fun each(cls: Class<*>, build: () -> RemoteViews) {
            val ids = manager.getAppWidgetIds(ComponentName(context, cls))
            if (ids.isNotEmpty()) {
                val views = build()
                ids.forEach { manager.updateAppWidget(it, views) }
            }
        }
        each(CaptureWidget::class.java) { capture(context) }
        each(NowWidget::class.java) { now(context, WidgetPicks.now(tasks, today)) }
        each(ProgressWidget::class.java) { progress(context, WidgetPicks.progress(tasks, today)) }
        each(QuietWidget::class.java) { quiet(context, settings) }
    }

    /** Loads the data itself; used when the system asks for an update. */
    fun refreshFromStore(context: Context, done: () -> Unit = {}) {
        val app = context.app
        app.scope.launch {
            try {
                refreshAll(app, app.database.taskDao().observeTasks().first(), app.settings.value)
            } finally {
                done()
            }
        }
    }

    private fun activity(context: Context, code: Int, intent: Intent) = PendingIntent.getActivity(
        context, code, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun openApp(context: Context) =
        activity(context, 2_400_000, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))

    private fun capture(context: Context) = RemoteViews(context.packageName, R.layout.widget_capture).apply {
        val open = activity(context, 2_400_001, Intent(context, CaptureActivity::class.java))
        setOnClickPendingIntent(R.id.root, open)
        setOnClickPendingIntent(R.id.add, open)
    }

    private fun now(context: Context, picks: List<Task>) = RemoteViews(context.packageName, R.layout.widget_now).apply {
        setOnClickPendingIntent(R.id.root, openApp(context))
        val rows = intArrayOf(R.id.row0, R.id.row1, R.id.row2)
        rows.forEachIndexed { i, row ->
            val t = picks.getOrNull(i)
            if (t == null) {
                setViewVisibility(row, View.GONE)
            } else {
                val emoji = t.emoji.ifEmpty { TaskEmoji.guess(t.title) }
                val time = t.dueTime?.let { " · " + Format.time(it) }.orEmpty()
                val mark = if (t.priority >= Priority.URGENT) "‼ " else if (t.priority == Priority.IMPORTANT) "! " else ""
                setTextViewText(row, "$mark$emoji ${t.title}$time".trim())
                setViewVisibility(row, View.VISIBLE)
                setOnClickPendingIntent(row, activity(context, 2_410_000 + i, MainActivity.openTask(context, t.id)))
            }
        }
        setViewVisibility(R.id.empty, if (picks.isEmpty()) View.VISIBLE else View.GONE)
    }

    private fun progress(context: Context, p: Pair<Int, Int>) = RemoteViews(context.packageName, R.layout.widget_progress).apply {
        setOnClickPendingIntent(R.id.root, openApp(context))
        val (done, total) = p
        setTextViewText(
            R.id.count,
            when {
                total == 0 -> "אין משימות להיום"
                done == total -> "הכל בוצע 🎉 ($done)"
                else -> "$done מתוך $total בוצעו"
            },
        )
        setProgressBar(R.id.bar, 100, if (total == 0) 0 else done * 100 / total, false)
    }

    private fun quiet(context: Context, s: AppSettings) = RemoteViews(context.packageName, R.layout.widget_quiet).apply {
        val until = maxOf(s.quietUntil, s.focusUntil)
        val on = System.currentTimeMillis() < until
        setTextViewText(R.id.icon, if (on) "🌙" else "🔔")
        val time = Instant.ofEpochMilli(until).atZone(ZoneId.systemDefault()).toLocalTime()
        setTextViewText(R.id.status, if (on) "שקט עד " + Format.time(time.hour * 60 + time.minute) else "שקט לשעה")
        setContentDescription(R.id.root, if (on) "שקט פעיל. נגיעה מחזירה התראות רגילות" else "נגיעה משתיקה התראות לשעה")
        setOnClickPendingIntent(
            R.id.root,
            PendingIntent.getBroadcast(
                context, 2_400_002, Intent(context, QuietWidget::class.java).setAction(QuietWidget.TOGGLE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            ),
        )
    }

    internal fun toggleQuiet(context: Context) {
        val store = context.app.settings
        val alarms = context.getSystemService(AlarmManager::class.java)
        val end = PendingIntent.getBroadcast(
            context, 2_400_003, Intent(context, QuietWidget::class.java).setAction(QuietWidget.END),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val now = System.currentTimeMillis()
        if (now < store.value.quietUntil) {
            store.update { it.copy(quietUntil = 0L) }
            alarms.cancel(end)
        } else {
            val until = now + QUIET_MINUTES * 60_000L
            store.update { it.copy(quietUntil = until) }
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, until, end)
        }
    }
}

/** Base: on a system update, redraw from the database. */
abstract class MazkirutWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        Widgets.refreshFromStore(context) { pending.finish() }
    }
}

class CaptureWidget : MazkirutWidget()
class NowWidget : MazkirutWidget()
class ProgressWidget : MazkirutWidget()

class QuietWidget : MazkirutWidget() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            TOGGLE -> Widgets.toggleQuiet(context)
            END -> context.app.settings.update { it.copy(quietUntil = 0L) }
            else -> return super.onReceive(context, intent)
        }
        val pending = goAsync()
        Widgets.refreshFromStore(context) { pending.finish() }
    }

    companion object {
        const val TOGGLE = "com.londkirs.mazkirut.QUIET_TOGGLE"
        const val END = "com.londkirs.mazkirut.QUIET_END"
    }
}
