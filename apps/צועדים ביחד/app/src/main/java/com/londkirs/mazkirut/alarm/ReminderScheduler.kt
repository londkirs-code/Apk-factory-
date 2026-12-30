package com.londkirs.mazkirut.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.Priority
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.receiver.ReminderReceiver
import com.londkirs.mazkirut.ui.MainActivity
import com.londkirs.mazkirut.util.TaskTime

/**
 * Registers the alarms of a task: the reminder itself, a ring-again while a loud reminder is not
 * answered, and the "ביצעת כבר?" follow-up. Each has its own request code (task id * 8 + slot).
 */
class ReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(task: Task, allowRecentPast: Boolean) {
        cancel(task.id)
        val trigger = TaskTime.alarmTrigger(task, System.currentTimeMillis(), allowRecentPast) ?: return
        val remindAt = task.remindAt ?: return
        val loud = AlertType.from(task.alertType) == AlertType.ALARM ||
            (AlertType.from(task.alertType) == AlertType.AUTO && task.priority >= Priority.IMPORTANT)
        set(trigger, intent(task.id, ReminderReceiver.ACTION_REMIND, SLOT_REMIND, remindAt, 0), alarmClock = loud, taskId = task.id)
    }

    /** Ring again in [minutes] if nobody answers. */
    fun scheduleRepeat(taskId: Long, remindAt: Long, attempt: Int, minutes: Int) {
        val at = System.currentTimeMillis() + minutes * 60_000L
        set(at, intent(taskId, ReminderReceiver.ACTION_REPEAT, SLOT_REPEAT, remindAt, attempt), alarmClock = false, taskId = taskId)
    }

    /** Ask "ביצעת כבר?" in [minutes]. */
    fun scheduleFollowUp(taskId: Long, remindAt: Long, count: Int, minutes: Int) {
        val at = System.currentTimeMillis() + minutes * 60_000L
        set(at, intent(taskId, ReminderReceiver.ACTION_FOLLOW_UP, SLOT_FOLLOW_UP, remindAt, count), alarmClock = false, taskId = taskId)
    }

    /** Shabbat / holiday: the reminder comes back at [atMs] (same identity, so it is not stale). */
    fun deferTo(taskId: Long, remindAt: Long, atMs: Long) {
        set(atMs, intent(taskId, ReminderReceiver.ACTION_REMIND, SLOT_REMIND, remindAt, 0), alarmClock = false, taskId = taskId)
    }

    /** The user answered: no more ringing again (the follow-up stays). */
    fun cancelRepeat(taskId: Long) {
        alarmManager.cancel(intent(taskId, ReminderReceiver.ACTION_REPEAT, SLOT_REPEAT, 0, 0))
    }

    fun cancel(taskId: Long) {
        alarmManager.cancel(intent(taskId, ReminderReceiver.ACTION_REMIND, SLOT_REMIND, 0, 0))
        alarmManager.cancel(intent(taskId, ReminderReceiver.ACTION_REPEAT, SLOT_REPEAT, 0, 0))
        alarmManager.cancel(intent(taskId, ReminderReceiver.ACTION_FOLLOW_UP, SLOT_FOLLOW_UP, 0, 0))
        // Request code used by version 0.2 and earlier.
        alarmManager.cancel(intent(taskId, ReminderReceiver.ACTION_REMIND, -1, 0, 0))
    }

    private fun set(trigger: Long, operation: PendingIntent, alarmClock: Boolean, taskId: Long) {
        val exactAllowed = Permissions.exactAlarmsAllowed(context)
        try {
            when {
                exactAllowed && alarmClock -> {
                    val show = PendingIntent.getActivity(
                        context, taskId.toInt(), Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                    alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(trigger, show), operation)
                }
                exactAllowed -> alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
                else -> alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
            }
        } catch (e: SecurityException) {
            // Exact alarms were revoked between the check and the call: fall back to an inexact alarm.
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, operation)
        }
    }

    private fun intent(taskId: Long, action: String, slot: Int, remindAt: Long, count: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(action)
            .putExtra(EXTRA_TASK_ID, taskId)
            .putExtra(EXTRA_REMIND_AT, remindAt)
            .putExtra(EXTRA_COUNT, count)
        val code = if (slot < 0) taskId.toInt() else (taskId * 8 + slot).toInt()
        return PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object {
        const val EXTRA_TASK_ID = "taskId"
        const val EXTRA_REMIND_AT = "remindAt"
        const val EXTRA_COUNT = "count"
        private const val SLOT_REMIND = 1
        private const val SLOT_REPEAT = 2
        private const val SLOT_FOLLOW_UP = 3
    }
}
