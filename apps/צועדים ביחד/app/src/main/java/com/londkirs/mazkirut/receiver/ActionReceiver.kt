package com.londkirs.mazkirut.receiver

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.alarm.ReminderScheduler
import com.londkirs.mazkirut.app
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Buttons on a reminder or on "ביצעת כבר?": done, put off, not relevant. */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, 0L)
        val action = intent.action ?: return
        Notifications.cancel(context, Notifications.notificationId(taskId))
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                perform(context.applicationContext, taskId, action)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_DONE = "com.londkirs.mazkirut.DONE"
        const val ACTION_SNOOZE_10 = "com.londkirs.mazkirut.SNOOZE_10"
        const val ACTION_SNOOZE_HOUR = "com.londkirs.mazkirut.SNOOZE_HOUR"
        const val ACTION_EVENING = "com.londkirs.mazkirut.EVENING"
        const val ACTION_TOMORROW = "com.londkirs.mazkirut.TOMORROW"
        /** "ביצעת כבר?" -> "עדיין לא": ask again later, nothing else changes. */
        const val ACTION_NOT_YET = "com.londkirs.mazkirut.NOT_YET"
        /** "לא רלוונטי": close the task without doing it. */
        const val ACTION_IRRELEVANT = "com.londkirs.mazkirut.IRRELEVANT"
        /** Only closes the notification (and stops the alarm sound). */
        const val ACTION_DISMISS = "com.londkirs.mazkirut.DISMISS"

        suspend fun perform(context: Context, taskId: Long, action: String) {
            val repo = context.app.repository
            val scheduler = ReminderScheduler(context)
            scheduler.cancelRepeat(taskId) // any answer stops the ringing-again
            when (action) {
                ACTION_DONE -> repo.setDone(taskId, true)
                ACTION_SNOOZE_10 -> repo.snoozeMinutes(taskId, 10)
                ACTION_SNOOZE_HOUR -> repo.snoozeMinutes(taskId, 60)
                ACTION_EVENING -> repo.snoozeEvening(taskId)
                ACTION_TOMORROW -> repo.snoozeTomorrow(taskId)
                ACTION_IRRELEVANT -> repo.dismiss(taskId)
                ACTION_NOT_YET -> Unit // the next follow-up is already scheduled
            }
        }

        private val slots = listOf(
            ACTION_DONE, ACTION_SNOOZE_10, ACTION_SNOOZE_HOUR, ACTION_EVENING,
            ACTION_TOMORROW, ACTION_NOT_YET, ACTION_IRRELEVANT, ACTION_DISMISS,
        )

        fun pending(context: Context, taskId: Long, action: String): PendingIntent {
            val intent = Intent(context, ActionReceiver::class.java)
                .setAction(action)
                .putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
            val code = (taskId * 16 + slots.indexOf(action).coerceAtLeast(0) + 1000).toInt()
            return PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
    }
}
