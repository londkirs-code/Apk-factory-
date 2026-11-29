package com.londkirs.mazkirut.alarm

import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.receiver.ReminderReceiver
import com.londkirs.mazkirut.ui.MainActivity
import com.londkirs.mazkirut.util.TaskTime
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

class ReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(task: Task, allowRecentPast: Boolean) {
        cancel(task.id)
        val trigger = TaskTime.alarmTrigger(task, System.currentTimeMillis(), allowRecentPast) ?: return
        val operation = reminderIntent(task.id, task.remindAt ?: return)

        val exactAllowed = Permissions.exactAlarmsAllowed(context)
        try {
            when {
                exactAllowed && AlertType.from(task.alertType) == AlertType.ALARM -> {
                    val show = PendingIntent.getActivity(
                        context, task.id.toInt(),
                        Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(trigger, show), operation)
                }
                exactAllowed ->
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
                else ->
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
            }
        } catch (e: SecurityException) {
            // Exact alarms were revoked between the check and the call: fall back to an inexact alarm.
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
        }
    }

    fun cancel(taskId: Long) {
        alarmManager.cancel(reminderIntent(taskId, 0L))
    }

    private fun reminderIntent(taskId: Long, remindAt: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_REMIND)
            .putExtra(EXTRA_TASK_ID, taskId)
            .putExtra(EXTRA_REMIND_AT, remindAt)
        return PendingIntent.getBroadcast(
            context, taskId.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val EXTRA_TASK_ID = "taskId"
        const val EXTRA_REMIND_AT = "remindAt"
    }
}
