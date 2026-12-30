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
import com.londkirs.mazkirut.data.model.AppSettings
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.Places
import com.londkirs.mazkirut.util.Zman
import com.londkirs.mazkirut.util.ZmanAlerts
import com.londkirs.mazkirut.util.Zmanim
import java.time.LocalDateTime
import java.time.ZoneId

/** A gentle alert before a chosen time of the day; then the next one is lined up. */
class ZmanReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val settings = context.app.settings.value
        val zman = Zman.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA) }
        if (zman != null && Permissions.notificationsAllowed(context)) {
            val zone = ZoneId.systemDefault()
            val place = Places.byName(settings.placeName)
            val at = zman.pick(Zmanim.day(LocalDateTime.now().toLocalDate(), place, zone))
            val n = NotificationCompat.Builder(context, Notifications.CHANNEL_ZMANIM)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(zman.label + (at?.let { " ב־" + Format.time(it.hour * 60 + it.minute) } ?: ""))
                .setContentText("בעוד ${settings.zmanLead} דקות · ${place.name}")
                .setAutoCancel(true)
                .build()
            try { NotificationManagerCompat.from(context).notify(2_500_000 + zman.ordinal, n) } catch (_: SecurityException) { }
        }
        schedule(context, settings)
    }

    companion object {
        private const val EXTRA = "zman"

        fun schedule(context: Context, settings: AppSettings) {
            val am = context.getSystemService(AlarmManager::class.java)
            val chosen = settings.zmanAlerts.mapNotNull { n -> Zman.entries.firstOrNull { it.name == n } }.toSet()
            val zone = ZoneId.systemDefault()
            val next = ZmanAlerts.next(LocalDateTime.now(), chosen, settings.zmanLead, Places.byName(settings.placeName), zone, settings.abroad)
            val pi = PendingIntent.getBroadcast(
                context, 2_500_100,
                Intent(context, ZmanReceiver::class.java).putExtra(EXTRA, next?.first?.name),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            am.cancel(pi)
            next ?: return
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.second.atZone(zone).toInstant().toEpochMilli(), pi)
        }
    }
}
