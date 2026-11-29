package com.londkirs.mazkirut.receiver

import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.alarm.ReminderScheduler
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Handles the "בוצע / עוד 10 דקות / מחר" buttons on a reminder notification. */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, 0L)
        val action = intent.action ?: return
        Notifications.cancel(context, Notifications.notificationId(taskId))
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                perform(context, taskId, action)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_DONE = "com.londkirs.mazkirut.DONE"
        const val ACTION_SNOOZE_10 = "com.londkirs.mazkirut.SNOOZE_10"
        const val ACTION_TOMORROW = "com.londkirs.mazkirut.TOMORROW"
        /** Only closes the notification (and stops the alarm sound). */
        const val ACTION_DISMISS = "com.londkirs.mazkirut.DISMISS"

        suspend fun perform(context: Context, taskId: Long, action: String) {
            val repo = context.app.repository
            when (action) {
                ACTION_DONE -> repo.setDone(taskId, true)
                ACTION_SNOOZE_10 -> repo.snoozeMinutes(taskId, 10)
                ACTION_TOMORROW -> repo.snoozeTomorrow(taskId)
            }
        }

        fun pending(context: Context, taskId: Long, action: String): PendingIntent {
            val intent = Intent(context, ActionReceiver::class.java)
                .setAction(action)
                .putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
            val code = (taskId.toInt() * 4) + when (action) {
                ACTION_DONE -> 1
                ACTION_SNOOZE_10 -> 2
                ACTION_TOMORROW -> 3
                else -> 0
            }
            return PendingIntent.getBroadcast(
                context, code, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
