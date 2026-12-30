package com.londkirs.mazkirut.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.alarm.ReminderScheduler
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.EventType
import com.londkirs.mazkirut.util.AlertPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * A reminder is due (REMIND), a loud reminder is still unanswered (REPEAT), or it is time to ask
 * "ביצעת כבר?" (FOLLOW_UP).
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in setOf(ACTION_REMIND, ACTION_REPEAT, ACTION_FOLLOW_UP)) return
        val taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, 0L)
        val remindAt = intent.getLongExtra(ReminderScheduler.EXTRA_REMIND_AT, 0L)
        val count = intent.getIntExtra(ReminderScheduler.EXTRA_COUNT, 0)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                handle(context.applicationContext, action, taskId, remindAt, count)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun handle(context: Context, action: String, taskId: Long, remindAt: Long, count: Int) {
        val app = context.app
        val repo = app.repository
        val settings = app.settings.value
        val scheduler = ReminderScheduler(context)
        val task = repo.getTask(taskId) ?: return
        // Ignore stale alarms: the task was finished or moved since.
        if (task.done || task.remindAt != remindAt) return

        // A quiet frame: nothing rings; the reminder comes back when it ends.
        if (settings.inFrame()) {
            if (action == ACTION_REMIND) {
                scheduler.deferTo(task.id, remindAt, settings.frameEnd + 30_000L)
                app.settings.update { it.copy(frameDeferred = it.frameDeferred + 1) }
            }
            return
        }

        // Shabbat and holidays: nothing rings; the reminder comes back after nightfall.
        if (settings.shabbatQuiet) {
            val zone = java.time.ZoneId.systemDefault()
            val place = com.londkirs.mazkirut.util.Places.byName(settings.placeName)
            val now = java.time.LocalDateTime.now()
            if (com.londkirs.mazkirut.util.Holidays.quietNow(now, place, zone, settings.abroad)) {
                if (action == ACTION_REMIND) {
                    val end = com.londkirs.mazkirut.util.Holidays.quietEnds(now, place, zone, settings.abroad)
                    scheduler.deferTo(task.id, remindAt, end.atZone(zone).toInstant().toEpochMilli())
                }
                return
            }
        }

        when (action) {
            ACTION_REMIND, ACTION_REPEAT -> {
                val type = Notifications.showReminder(context, task, settings, attempt = count)
                if (action == ACTION_REMIND) {
                    repo.log(task.id, EventType.REMINDED)
                    repo.onOccurrenceReminded(task)
                    if (settings.followUpMinutes > 0) {
                        scheduler.scheduleFollowUp(task.id, remindAt, 1, settings.followUpMinutes)
                    }
                }
                val next = count + 1
                val allowed = settings.maxRepeats == 0 || next <= settings.maxRepeats
                if (type != null && AlertPolicy.repeatsUntilAnswered(type) && settings.repeatMinutes > 0 && allowed) {
                    scheduler.scheduleRepeat(task.id, remindAt, next, settings.repeatMinutes)
                }
            }
            ACTION_FOLLOW_UP -> {
                Notifications.showFollowUp(context, task)
                repo.log(task.id, EventType.FOLLOW_UP)
                if (count < AlertPolicy.followUpTimes(settings.intensity) && settings.followUpMinutes > 0) {
                    scheduler.scheduleFollowUp(task.id, remindAt, count + 1, settings.followUpMinutes)
                }
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "com.londkirs.mazkirut.REMIND"
        const val ACTION_REPEAT = "com.londkirs.mazkirut.REPEAT"
        const val ACTION_FOLLOW_UP = "com.londkirs.mazkirut.FOLLOW_UP"
    }
}
