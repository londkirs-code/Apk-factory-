package com.londkirs.mazkirut.receiver

import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.alarm.ReminderScheduler
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Fires when a reminder is due and shows it with the task's alert type. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMIND) return
        val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, 0L)
        val remindAt = intent.getLongExtra(ReminderScheduler.EXTRA_REMIND_AT, 0L)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val task = context.app.repository.getTask(taskId)
                // Ignore stale alarms: the task was deleted, finished or rescheduled.
                if (task != null && !task.done && task.remindAt == remindAt) {
                    Notifications.show(context.applicationContext, task)
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "com.londkirs.mazkirut.REMIND"
    }
}
