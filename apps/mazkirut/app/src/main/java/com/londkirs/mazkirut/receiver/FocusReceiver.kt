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
import com.londkirs.mazkirut.ui.MainActivity

/** End of a focus session: the quiet ends and a gentle "איך הלך?" appears. */
class FocusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        context.app.settings.update { it.copy(focusUntil = 0L) }
        if (!Permissions.notificationsAllowed(context)) return
        val open = PendingIntent.getActivity(
            context, 2_300_001,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, Notifications.CHANNEL_RITUALS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("הזמן נגמר. איך הלך?")
            .setContentText("אפשר לסמן שהשלב בוצע, או להמשיך עוד קצת")
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try { NotificationManagerCompat.from(context).notify(2_300_000, n) } catch (_: SecurityException) { }
    }

    companion object {
        private fun pending(context: Context) = PendingIntent.getBroadcast(
            context, 2_300_002, Intent(context, FocusReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        fun schedule(context: Context, at: Long) {
            context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(context))
        }

        fun cancel(context: Context) = context.getSystemService(AlarmManager::class.java).cancel(pending(context))
    }
}
