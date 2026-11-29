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
        val notificationId = NOTIFICATION_BASE + habitId.toInt()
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
                        val n = NotificationCompat.Builder(context, Notifications.CHANNEL_HABITS)
                            .setSmallIcon(R.drawable.ic_notification)
                            .setContentTitle(listOf(habit.emoji, habit.title).filter { it.isNotBlank() }.joinToString(" "))
                            .setContentText(text)
                            .setAutoCancel(true)
                            .addAction(0, "עשיתי", scheduler.pending(habitId, ACTION_DONE))
                            .addAction(0, "עוד 10 דק'", scheduler.pending(habitId, ACTION_LATER))
                            .addAction(0, "לא היום", scheduler.pending(habitId, ACTION_SKIP))
                            .build()
                        try { NotificationManagerCompat.from(context).notify(notificationId, n) } catch (_: SecurityException) { }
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

        fun slot(action: String) = when (action) {
            ACTION_DONE -> 1
            ACTION_LATER -> 2
            ACTION_SKIP -> 3
            else -> 0
        }
    }
}
