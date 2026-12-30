package com.londkirs.mazkirut.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.londkirs.mazkirut.R
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.alarm.Permissions
import com.londkirs.mazkirut.app

/** End of a quiet frame: one summary of what waited. */
class QuietFrameReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val s = context.app.settings
        val waited = s.value.frameDeferred
        val title = s.value.frameTitle
        s.update { it.copy(frameStart = 0L, frameEnd = 0L, frameDeferred = 0, frameTitle = "") }
        if (!Permissions.notificationsAllowed(context)) return
        val text = when (waited) {
            0 -> "לא חיכה לך כלום. אפשר להמשיך"
            1 -> "תזכורת אחת חיכתה לך, והיא מגיעה עכשיו"
            else -> "$waited תזכורות חיכו לך, והן מגיעות עכשיו"
        }
        val n = NotificationCompat.Builder(context, Notifications.CHANNEL_RITUALS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle((if (title.isNotBlank()) "$title · " else "") + "השקט הסתיים")
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        try { NotificationManagerCompat.from(context).notify(2_700_000, n) } catch (_: SecurityException) { }
    }

    companion object {
        private fun pending(context: Context) = PendingIntent.getBroadcast(
            context, 2_700_001, Intent(context, QuietFrameReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        fun start(context: Context, title: String, startAt: Long, endAt: Long) {
            context.app.settings.update { it.copy(frameTitle = title, frameStart = startAt, frameEnd = endAt, frameDeferred = 0) }
            context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endAt, pending(context))
        }

        fun end(context: Context) {
            context.getSystemService(AlarmManager::class.java).cancel(pending(context))
            QuietFrameReceiver().onReceive(context, Intent())
        }
    }
}
