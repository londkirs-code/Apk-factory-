package com.londkirs.mazkirut.reminders

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.londkirs.mazkirut.R
import com.londkirs.mazkirut.data.AlertType
import com.londkirs.mazkirut.data.Task
import com.londkirs.mazkirut.ui.Format
import com.londkirs.mazkirut.ui.MainActivity

object Notifications {
    private const val CH_GENTLE = "gentle_v1"
    private const val CH_NORMAL = "normal_v1"
    private const val CH_FULL = "fullscreen_v1"
    private const val CH_ALARM = "alarm_v1"
    const val TEST_ID = Int.MAX_VALUE - 1

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val gentle = NotificationChannel(CH_GENTLE, "תזכורת עדינה", NotificationManager.IMPORTANCE_LOW).apply {
            description = "בלי צליל, רק בשורת ההתראות"
            setSound(null, null)
            enableVibration(false)
        }
        val normal = NotificationChannel(CH_NORMAL, "תזכורת רגילה", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "צליל ורטט"
            enableVibration(true)
        }
        val full = NotificationChannel(CH_FULL, "תזכורת במסך מלא", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "נפתחת על כל המסך ומחכה לתגובה"
            enableVibration(true)
        }
        val alarmAudio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val alarm = NotificationChannel(CH_ALARM, "שעון מעורר", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "מצלצלת עד שמגיבים"
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarmAudio)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 800, 600, 800, 600)
            setBypassDnd(true)
        }
        nm.createNotificationChannels(listOf(gentle, normal, full, alarm))
    }

    private fun channelFor(type: AlertType) = when (type) {
        AlertType.GENTLE -> CH_GENTLE
        AlertType.NORMAL -> CH_NORMAL
        AlertType.FULL_SCREEN -> CH_FULL
        AlertType.ALARM -> CH_ALARM
    }

    fun notificationId(taskId: Long): Int = taskId.toInt()

    fun show(context: Context, task: Task, isTest: Boolean = false) {
        if (!Permissions.notificationsAllowed(context)) return
        val type = AlertType.from(task.alertType)
        val id = if (isTest) TEST_ID else notificationId(task.id)
        val text = buildString {
            if (isTest) append("כך תיראה תזכורת מסוג \"${Format.alertName(type)}\"")
            else {
                append(Format.dueLabel(task))
                if (task.note.isNotBlank()) append(" · ").append(task.note)
            }
        }

        val openApp = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, channelFor(type))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(task.title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setCategory(if (type == AlertType.ALARM) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setPriority(
                when (type) {
                    AlertType.GENTLE -> NotificationCompat.PRIORITY_LOW
                    AlertType.NORMAL -> NotificationCompat.PRIORITY_HIGH
                    else -> NotificationCompat.PRIORITY_MAX
                }
            )

        if (!isTest) {
            builder.addAction(0, "בוצע", ActionReceiver.pending(context, task.id, ActionReceiver.ACTION_DONE))
            builder.addAction(0, "עוד 10 דקות", ActionReceiver.pending(context, task.id, ActionReceiver.ACTION_SNOOZE_10))
            builder.addAction(0, "מחר", ActionReceiver.pending(context, task.id, ActionReceiver.ACTION_TOMORROW))
        }

        if (type == AlertType.FULL_SCREEN || type == AlertType.ALARM) {
            val fullScreen = PendingIntent.getActivity(
                context, id,
                AlarmActivity.intent(context, if (isTest) -1L else task.id, type, task.title),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.setFullScreenIntent(fullScreen, true)
            builder.setContentIntent(fullScreen)
            builder.setOngoing(type == AlertType.ALARM)
        }

        val notification = builder.build()
        if (type == AlertType.ALARM) {
            // Keep ringing until the user responds.
            notification.flags = notification.flags or Notification.FLAG_INSISTENT
        }
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (e: SecurityException) {
            // Notification permission was revoked; nothing to show.
        }
    }

    fun cancel(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
