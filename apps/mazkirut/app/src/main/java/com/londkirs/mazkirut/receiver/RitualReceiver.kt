package com.londkirs.mazkirut.receiver

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.londkirs.mazkirut.R
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.alarm.Permissions
import com.londkirs.mazkirut.alarm.Ritual
import com.londkirs.mazkirut.alarm.RitualScheduler
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.ui.MainActivity

/** Time for a ritual: a calm notification that opens the ritual screen, then the next one is lined up. */
class RitualReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val ritual = Ritual.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA) } ?: return
        val settings = context.app.settings.value
        if (Permissions.notificationsAllowed(context) && !com.londkirs.mazkirut.util.Holidays.quietNow(settings) && !settings.inFrame() &&
            (if (ritual == Ritual.WEEKLY) settings.has(com.londkirs.mazkirut.data.model.Tool.PROGRESS) else settings.has(com.londkirs.mazkirut.data.model.Tool.RITUALS))) {
            val (title, text) = when (ritual) {
                Ritual.MORNING -> "בוקר טוב" to "דקה לסדר את היום: מה יש היום"
                Ritual.NOON -> "רגע של צהריים" to "מה נשאר להיום"
                Ritual.EVENING -> "בוא נסגור את היום" to "מה נעשה, ומה עובר למחר"
                Ritual.WEEKLY -> "סיכום השבוע" to "מה הצלחת השבוע"
            }
            val open = PendingIntent.getActivity(
                context, 2_100_000 + ritual.ordinal, MainActivity.openRitual(context, ritual),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val n = NotificationCompat.Builder(context, Notifications.CHANNEL_RITUALS)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
            try { NotificationManagerCompat.from(context).notify(2_200_000 + ritual.ordinal, n) } catch (_: SecurityException) { }
        }
        RitualScheduler(context).schedule(ritual, settings)
    }

    companion object {
        const val ACTION = "com.londkirs.mazkirut.RITUAL"
        const val EXTRA = "ritual"
    }
}
