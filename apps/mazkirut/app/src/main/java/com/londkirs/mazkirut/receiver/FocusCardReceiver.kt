package com.londkirs.mazkirut.receiver

import android.app.AlarmManager
import android.app.AppOpsManager
import android.app.PendingIntent
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.londkirs.mazkirut.R
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.alarm.Permissions
import com.londkirs.mazkirut.alarm.openOverApps
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.ui.MainActivity
import com.londkirs.mazkirut.util.FocusWatch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * "כרטיס מיקוד". While it is on, a light check runs every few minutes (only while the screen is on):
 * if one of the chosen apps has been on the screen longer than the limit, a gentle card asks
 * "זה המקום שבו רצית להיות?" and offers the next task.
 */
class FocusCardReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                handle(context.applicationContext, intent.action)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handle(context: Context, action: String?) {
        val store = context.app.settings
        when (action) {
            ACTION_SNOOZE -> {
                cancelCard(context)
                store.update { it.copy(focusSnoozedUntil = System.currentTimeMillis() + 15 * 60_000L, focusShownFor = -1L) }
            }
            ACTION_OK -> cancelCard(context)
            else -> {
                val s = store.value
                if (!s.focusCard) return
                schedule(context)
                if (s.focusApps.isEmpty() || !usageAllowed(context)) return
                val power = context.getSystemService(PowerManager::class.java)
                if (power?.isInteractive != true) return
                val quiet = com.londkirs.mazkirut.util.Holidays.quietNow(s) || s.inFrame() ||
                    s.focusUntil > System.currentTimeMillis()
                if (quiet || !Permissions.notificationsAllowed(context)) return
                val now = System.currentTimeMillis()
                val session = FocusWatch.current(events(context, now - (s.focusMinutes + 30) * 60_000L, now), ignoredPackages(context))
                if (!FocusWatch.shouldShow(session, now, s.focusApps, s.focusMinutes, s.focusSnoozedUntil, s.focusShownFor)) return
                session ?: return
                store.update { it.copy(focusShownFor = session.since) }
                val minutes = ((now - session.since) / 60_000L).toInt()
                val task = FocusWatch.nextTask(context.app.repository.tasks.first(), LocalDate.now().toEpochDay())
                showCard(context, appLabel(context, session.pkg), minutes, task?.title)
            }
        }
    }

    private fun showCard(context: Context, app: String, minutes: Int, next: String?) {
        val open = PendingIntent.getActivity(
            context, REQUEST_OPEN,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = "כבר $minutes דקות ב־$app." + (next?.let { " הבא בתור: $it" } ?: "")
        val n = NotificationCompat.Builder(context, Notifications.CHANNEL_FOCUS_CARD)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("זה המקום שבו רצית להיות?")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .addAction(0, if (next != null) "לעבור למשימה" else "לפתוח את צועדים ביחד", open)
            .addAction(0, "עוד רבע שעה", pending(context, ACTION_SNOOZE))
            .addAction(0, "אני בסדר", pending(context, ACTION_OK))
            .setTimeoutAfter(10 * 60_000L)
            .build()
        try { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, n) } catch (_: SecurityException) { }
        // With "הצגה מעל אפליקציות" the card opens over the app itself; the notification stays as a fallback.
        context.openOverApps(com.londkirs.mazkirut.ui.FocusCardActivity.intent(context, text, next))
    }

    private fun events(context: Context, from: Long, to: Long): List<FocusWatch.Event> {
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptyList()
        val out = mutableListOf<FocusWatch.Event>()
        val events = usm.queryEvents(from, to) ?: return emptyList()
        val e = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            @Suppress("DEPRECATION")
            val kind = when (e.eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> FocusWatch.Kind.FOREGROUND
                UsageEvents.Event.MOVE_TO_BACKGROUND -> FocusWatch.Kind.BACKGROUND
                SCREEN_NON_INTERACTIVE, KEYGUARD_SHOWN -> FocusWatch.Kind.SCREEN_OFF
                else -> null
            } ?: continue
            out += FocusWatch.Event(e.packageName.orEmpty(), kind, e.timeStamp)
        }
        return out
    }

    private fun ignoredPackages(context: Context): Set<String> {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val launchers = context.packageManager.queryIntentActivities(home, 0).map { it.activityInfo.packageName }
        return (launchers + context.packageName + "com.android.systemui").toSet()
    }

    private fun cancelCard(context: Context) = NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)

    companion object {
        const val ACTION_TICK = "com.londkirs.mazkirut.FOCUS_CARD_TICK"
        const val ACTION_SNOOZE = "com.londkirs.mazkirut.FOCUS_CARD_SNOOZE"
        const val ACTION_OK = "com.londkirs.mazkirut.FOCUS_CARD_OK"
        private const val NOTIFICATION_ID = 1_700_000_001
        private const val REQUEST_OPEN = 7101
        private const val CHECK_EVERY_MS = 4 * 60_000L
        // UsageEvents.Event constants added in API 28; same values on older phones simply never appear.
        private const val SCREEN_NON_INTERACTIVE = 16
        private const val KEYGUARD_SHOWN = 17

        private fun pending(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
            context, action.hashCode(),
            Intent(context, FocusCardReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        /** Next check in a few minutes. Inexact on purpose: no exact-alarm cost, and Doze pauses it with the screen off. */
        fun schedule(context: Context) {
            val am = context.getSystemService(AlarmManager::class.java) ?: return
            am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME, android.os.SystemClock.elapsedRealtime() + CHECK_EVERY_MS, pending(context, ACTION_TICK))
        }

        fun stop(context: Context) {
            context.getSystemService(AlarmManager::class.java)?.cancel(pending(context, ACTION_TICK))
        }

        /** Turns the checks on or off to match the setting. */
        fun sync(context: Context, on: Boolean) = if (on) schedule(context) else stop(context)

        /** "גישה לנתוני שימוש" (Usage access), given by the user in the phone's settings. */
        fun usageAllowed(context: Context): Boolean {
            val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
            @Suppress("DEPRECATION")
            val mode = if (Build.VERSION.SDK_INT >= 29)
                ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
            else ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
            return mode == AppOpsManager.MODE_ALLOWED
        }

        fun appLabel(context: Context, pkg: String): String = try {
            val pm = context.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            pkg
        }

        /** Apps with an icon in the launcher, by name (for choosing which to watch). */
        fun launchableApps(context: Context): List<Pair<String, String>> {
            val pm = context.packageManager
            val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            return pm.queryIntentActivities(main, 0)
                .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .filter { it.first != context.packageName }
                .distinctBy { it.first }
                .sortedBy { it.second }
        }
    }
}
