package com.londkirs.mazkirut.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.londkirs.mazkirut.R
import com.londkirs.mazkirut.alarm.AlarmRinger
import com.londkirs.mazkirut.alarm.UserAlarmStore
import com.londkirs.mazkirut.alarm.UserAlarmScheduler\nimport com.londkirs.mazkirut.alarm.openOverApps
import com.londkirs.mazkirut.alarm.ReminderScheduler
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.ui.AlarmActivity

class UserAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FIRE) return
        val id = intent.getLongExtra(EXTRA_ID, -1L)
        val alarm = UserAlarmStore.all(context).firstOrNull { it.id == id && it.enabled } ?: return
        val recurring = alarm.days.isNotEmpty()
        if (recurring) UserAlarmScheduler(context).scheduleAll()
        else UserAlarmStore.save(context, UserAlarmStore.all(context).map { if (it.id == id) it.copy(enabled = false) else it })

        val title = alarm.label.ifBlank { "שעון מעורר" }
        val activity = Intent(context, AlarmActivity::class.java)
            .putExtra(ReminderScheduler.EXTRA_TASK_ID, -1L)
            .putExtra("title", title)
            .putExtra("type", "ALARM")\n            .putExtra(EXTRA_ID, id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val fullScreen = PendingIntent.getActivity(
            context, id.toInt(), activity,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val nm = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "שעונים מעוררים", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "שעונים מעוררים שהוגדרו בצועדים ביחד"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            })
        }
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText("הגיע הזמן")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreen, true)
            .setContentIntent(fullScreen)
            .build()
        try { NotificationManagerCompat.from(context).notify(id.toInt(), notification) } catch (_: SecurityException) { }
        try { AlarmRinger.start(context, context.app.settings.value) } catch (_: Exception) { }
        if (Build.VERSION.SDK_INT < 29) {
            try { context.startActivity(activity) } catch (_: Exception) { }
        }
    }

    companion object {
        const val ACTION_FIRE = "com.londkirs.mazkirut.USER_ALARM_FIRE"
        const val EXTRA_ID = "userAlarmId"
        private const val CHANNEL = "user_system_alarms_v1"
    }
}
