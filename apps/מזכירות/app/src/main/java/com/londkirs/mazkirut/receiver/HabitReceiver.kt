package com.londkirs.mazkirut.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.londkirs.mazkirut.R
import com.londkirs.mazkirut.alarm.HabitScheduler
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.alarm.Permissions
import com.londkirs.mazkirut.alarm.openOverApps
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.util.HabitLogic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

/** A habit's time came (REMIND), or the user answered it from the notification. */
class HabitReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val habitId = intent.getLongExtra(EXTRA_HABIT, 0L)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                handle(context.applicationContext, action, habitId)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handle(context: Context, action: String, habitId: Long) {
        val goals = context.app.goals
        val habit = goals.getHabit(habitId) ?: return
        val notificationId = notificationId(habitId)
        val today = LocalDate.now()
        when (action) {
            ACTION_REMIND -> {
                val holyQuiet = com.londkirs.mazkirut.util.Holidays.quietNow(context.app.settings.value) || context.app.settings.value.inFrame()
                if (!habit.archived && !holyQuiet && Permissions.notificationsAllowed(context)) {
                    val logs = goals.recentLogs().first().filter { it.habitId == habitId }.associate { it.day to it.status }
                    if (logs[today.toEpochDay()] == null) {
                        val streak = HabitLogic.streak(habit, logs, today)
                        val text = if (streak >= 2) "$streak ימים ברצף, אל תשבור אותו" else "זמן להרגל קטן"
                        val scheduler = HabitScheduler(context)
                        val card = habit.alertType == com.londkirs.mazkirut.data.model.AlertType.FULL_SCREEN.name
                        val n = NotificationCompat.Builder(context, if (card) Notifications.CHANNEL_HABIT_CARD else Notifications.CHANNEL_HABITS)
                            .setSmallIcon(R.drawable.ic_notification)
                            .setContentTitle(listOf(habit.emoji, habit.title).filter { it.isNotBlank() }.joinToString(" "))
                            .setContentText(text)
                            .setAutoCancel(true)
                            .addAction(0, "עשיתי", scheduler.pending(habitId, ACTION_DONE))
                            .addAction(0, "עוד 10 דק'", scheduler.pending(habitId, ACTION_LATER))
                            .addAction(0, "לא היום", scheduler.pending(habitId, ACTION_SKIP))
                        if (card) {
                            // "כרטיס הרגל קופץ": the card opens over the screen; when the phone is in use,
                            // Android shows it as a heads-up notification and a tap opens the card.
                            val open = android.app.PendingIntent.getActivity(
                                context, notificationId,
                                com.londkirs.mazkirut.ui.HabitCardActivity.intent(context, habitId),
                                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                            )
                            n.setFullScreenIntent(open, true)
                                .setContentIntent(open)
                                .setPriority(NotificationCompat.PRIORITY_HIGH)
                                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        }
                        val shown = try { NotificationManagerCompat.from(context).notify(notificationId, n.build()); true } catch (_: SecurityException) { false }
                        if (shown && card) {
                            context.openOverApps(com.londkirs.mazkirut.ui.HabitCardActivity.intent(context, habitId))
                            com.londkirs.mazkirut.alarm.HabitChime.play(context)
                        }
                    }
                }
                goals.reschedule(habit)
            }
            ACTION_DONE -> { cancel(context, notificationId); goals.mark(habitId, today, HabitLogic.DONE) }
            ACTION_SKIP -> { cancel(context, notificationId); goals.mark(habitId, today, HabitLogic.SKIP) }
            ACTION_LATER -> { cancel(context, notificationId); HabitScheduler(context).later(habitId, 10) }
        }
    }

    private fun cancel(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)

    companion object {
        const val EXTRA_HABIT = "habitId"
        const val ACTION_REMIND = "com.londkirs.mazkirut.HABIT_REMIND"
        const val ACTION_DONE = "com.londkirs.mazkirut.HABIT_DONE"
        const val ACTION_LATER = "com.londkirs.mazkirut.HABIT_LATER"
        const val ACTION_SKIP = "com.londkirs.mazkirut.HABIT_SKIP"
        private const val NOTIFICATION_BASE = 1_500_000_000

        fun notificationId(habitId: Long) = NOTIFICATION_BASE + habitId.toInt()

        fun slot(action: String) = when (action) {
            ACTION_DONE -> 1
            ACTION_LATER -> 2
            ACTION_SKIP -> 3
            else -> 0
        }
    }
}
