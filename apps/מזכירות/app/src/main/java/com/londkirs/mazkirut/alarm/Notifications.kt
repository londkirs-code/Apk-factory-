package com.londkirs.mazkirut.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.londkirs.mazkirut.R
import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.AppSettings
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.receiver.ActionReceiver
import com.londkirs.mazkirut.ui.AlarmActivity
import com.londkirs.mazkirut.ui.MainActivity
import com.londkirs.mazkirut.util.AlertPolicy
import com.londkirs.mazkirut.util.DayClock
import com.londkirs.mazkirut.util.Format
import java.time.LocalTime

object Notifications {
    private const val CH_GENTLE = "gentle_v1"
    private const val CH_NORMAL = "normal_v1"
    private const val CH_FULL = "fullscreen_v1"
    private const val CH_ALARM = "alarm_v2"
    private const val CH_ALARM_OLD = "alarm_v1"
    private const val CH_FOLLOW_UP = "followup_v1"
    const val TEST_ID = Int.MAX_VALUE - 1
    const val CHANNEL_HABITS = "habits_v1"
    /** Popup habit card: high importance (needed for the full-screen card), no sound of its own: the app plays a soft tune. */
    const val CHANNEL_HABIT_CARD = "habit_card_v1"
    const val CHANNEL_FOCUS_CARD = "focus_card_v1"
    const val CHANNEL_TOGETHER = "together_v1"
    const val CHANNEL_RITUALS = "rituals_v1"
    const val CHANNEL_CALL = "call_v1"
    const val CHANNEL_ZMANIM = "zmanim_v1"

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val gentle = NotificationChannel(CH_GENTLE, "תזכורת עדינה", NotificationManager.IMPORTANCE_LOW).apply {
            description = "בלי צליל, רק בשורת ההתראות. כך מגיעות גם תזכורות בשעות שקט"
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
        // The alarm sound itself is played by AlarmRinger in a loop; the channel stays silent
        // so the two sounds never overlap.
        val alarm = NotificationChannel(CH_ALARM, "שעון מעורר", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "מצלצלת עד שמגיבים"
            setSound(null, null)
            enableVibration(false)
            setBypassDnd(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val followUp = NotificationChannel(CH_FOLLOW_UP, "ביצעת כבר?", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "שאלה קצרה אחרי שעבר זמן התזכורת"
        }
        val habits = NotificationChannel(CHANNEL_HABITS, "הרגלים", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "תזכורת עדינה לזמן של הרגל"
        }
        val habitCard = NotificationChannel(CHANNEL_HABIT_CARD, "כרטיס הרגל קופץ", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "כרטיס קטן על המסך בזמן של הרגל, עם מנגינה עדינה"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 80, 120, 80)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val focusCard = NotificationChannel(CHANNEL_FOCUS_CARD, "כרטיס מיקוד", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "\"זה המקום שבו רצית להיות?\" אחרי זמן ארוך באפליקציה שבחרת"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 60)
        }
        val together = NotificationChannel(CHANNEL_TOGETHER, "ביחד", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "בקשות חיבור, משימות שקיבלת, ומי סיים משימה שהעברת"
        }
        val rituals = NotificationChannel(CHANNEL_RITUALS, "טקסי בוקר וערב", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "דקה לסדר את היום: מה להשאיר, מה למחר ומה לוותר"
        }
        val call = NotificationChannel(CHANNEL_CALL, "בזמן שיחה", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "מה רצית להגיד למי שאתה מדבר איתו, עם רטט קצר"
            setSound(null, null)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 120)
        }
        val zmanim = NotificationChannel(CHANNEL_ZMANIM, "זמני היום", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "תזכורת עדינה לפני זמני היום שבחרת, ו\"אני בשרי\""
        }
        nm.deleteNotificationChannel(CH_ALARM_OLD)
        nm.createNotificationChannels(listOf(gentle, normal, full, alarm, followUp, habits, habitCard, focusCard, together, rituals, call, zmanim))
    }

    private fun channelFor(type: AlertType) = when (type) {
        AlertType.GENTLE -> CH_GENTLE
        AlertType.NORMAL, AlertType.AUTO -> CH_NORMAL
        AlertType.FULL_SCREEN -> CH_FULL
        AlertType.ALARM -> CH_ALARM
    }

    /** Test notifications use task id -1. */
    fun notificationId(taskId: Long): Int = if (taskId < 0) TEST_ID else taskId.toInt()

    /** How this task should alert right now, after intensity, importance and quiet hours. */
    fun resolveType(task: Task, settings: AppSettings): AlertType {
        val minute = LocalTime.now().let { it.hour * 60 + it.minute }
        val focusing = System.currentTimeMillis().let { it < settings.focusUntil || it < settings.quietUntil }
        val quiet = focusing || settings.quietEnabled && DayClock.inWindow(minute, settings.quietStart, settings.quietEnd)
        return AlertPolicy.resolve(AlertType.from(task.alertType), task.priority, settings.intensity, settings.custom, minute, quiet)
    }

    /** Shows a reminder. Returns the alert type used, or null if notifications are blocked. */
    fun showReminder(context: Context, task: Task, settings: AppSettings, attempt: Int = 0, isTest: Boolean = false): AlertType? {
        if (!Permissions.notificationsAllowed(context)) return null
        val type = if (isTest) AlertType.from(task.alertType).let { if (it == AlertType.AUTO) AlertType.NORMAL else it }
        else resolveType(task, settings)
        val id = notificationId(task.id)
        val text = buildString {
            if (isTest) append("כך תיראה תזכורת מסוג \"${Format.alertName(type)}\"")
            else {
                if (attempt > 0) append("שוב · ")
                append(Format.dueLabel(task))
                if (task.seriesId != null) append(" · חוזרת")
                if (task.note.isNotBlank()) append(" · ").append(task.note)
            }
        }

        val builder = NotificationCompat.Builder(context, channelFor(type))
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(task.title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp(context, id))
            .setAutoCancel(true)
            .setCategory(if (type == AlertType.ALARM) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setPriority(
                when (type) {
                    AlertType.GENTLE -> NotificationCompat.PRIORITY_LOW
                    AlertType.NORMAL, AlertType.AUTO -> NotificationCompat.PRIORITY_HIGH
                    else -> NotificationCompat.PRIORITY_MAX
                }
            )

        if (isTest) {
            builder.addAction(0, "סגירה", ActionReceiver.pending(context, -1L, ActionReceiver.ACTION_DISMISS))
        } else {
            builder.addAction(0, "בוצע", ActionReceiver.pending(context, task.id, ActionReceiver.ACTION_DONE))
            builder.addAction(0, "עוד 10 דקות", ActionReceiver.pending(context, task.id, ActionReceiver.ACTION_SNOOZE_10))
            builder.addAction(0, "בעוד שעה", ActionReceiver.pending(context, task.id, ActionReceiver.ACTION_SNOOZE_HOUR))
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
            builder.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        }

        return try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
            if (type == AlertType.ALARM) AlarmRinger.start(context, settings)
            // While the phone is in use Android shows a full-screen notification only as a banner;
            // with "הצגה מעל אפליקציות" the reminder opens on the screen for real.
            if (type == AlertType.FULL_SCREEN || type == AlertType.ALARM) {
                context.openOverApps(AlarmActivity.intent(context, if (isTest) -1L else task.id, type, task.title))
            }
            type
        } catch (e: SecurityException) {
            null
        }
    }

    /** "ביצעת כבר?" with yes / not yet / not relevant. */
    fun showFollowUp(context: Context, task: Task) {
        if (!Permissions.notificationsAllowed(context)) return
        val id = notificationId(task.id)
        val builder = NotificationCompat.Builder(context, CH_FOLLOW_UP)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("ביצעת כבר? ${task.title}")
            .setContentText(Format.dueLabel(task))
            .setContentIntent(openApp(context, id))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .addAction(0, "כן, בוצע", ActionReceiver.pending(context, task.id, ActionReceiver.ACTION_DONE))
            .addAction(0, "עדיין לא", ActionReceiver.pending(context, task.id, ActionReceiver.ACTION_NOT_YET))
            .addAction(0, "לא רלוונטי", ActionReceiver.pending(context, task.id, ActionReceiver.ACTION_IRRELEVANT))
        try {
            NotificationManagerCompat.from(context).notify(id, builder.build())
        } catch (_: SecurityException) {
        }
    }

    private fun openApp(context: Context, id: Int) = PendingIntent.getActivity(
        context, id,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Removes a reminder and stops the alarm sound if it is ringing. */
    fun cancel(context: Context, notificationId: Int) {
        AlarmRinger.stop()
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
