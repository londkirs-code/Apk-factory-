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

/** "אני בשרי": tells when dairy is allowed again. */
class MeatReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        context.app.settings.update { it.copy(meatUntil = 0L) }
        if (!Permissions.notificationsAllowed(context)) return
        val n = NotificationCompat.Builder(context, Notifications.CHANNEL_ZMANIM)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("אתה כבר חלבי 🥛")
            .setContentText("עברו ${context.app.settings.value.meatHours.let { if (it % 1f == 0f) it.toInt().toString() else it.toString() }} שעות מהבשר")
            .setAutoCancel(true)
            .build()
        try { NotificationManagerCompat.from(context).notify(2_600_000, n) } catch (_: SecurityException) { }
    }

    companion object {
        private fun pending(context: Context) = PendingIntent.getBroadcast(
            context, 2_600_001, Intent(context, MeatReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        fun start(context: Context) {
            val s = context.app.settings
            val until = System.currentTimeMillis() + (s.value.meatHours * 3_600_000L).toLong()
            s.update { it.copy(meatUntil = until) }
            context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, until, pending(context))
        }

        fun cancel(context: Context) {
            context.app.settings.update { it.copy(meatUntil = 0L) }
            context.getSystemService(AlarmManager::class.java).cancel(pending(context))
        }
    }
}
