package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.Task
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * All date/time rules for tasks and reminders, as pure functions (no Android types),
 * so they are covered by unit tests in app/src/test.
 */
object TaskTime {
    /** How late an alarm may be registered right after saving (a reminder set for "this minute"). */
    const val RECENT_PAST_GRACE_MS = 60_000L

    fun dueMillis(task: Task, zone: ZoneId = ZoneId.systemDefault()): Long? {
        val date = task.dueDate ?: return null
        val minutes = task.dueTime ?: return null
        return LocalDateTime.of(LocalDate.ofEpochDay(date), LocalTime.of(minutes / 60, minutes % 60))
            .atZone(zone).toInstant().toEpochMilli()
    }

    /** When the reminder should fire, according to the task's own settings; null = no reminder. */
    fun computeRemindAt(task: Task, zone: ZoneId = ZoneId.systemDefault()): Long? {
        if (!task.reminderOn || task.done) return null
        val due = dueMillis(task, zone) ?: return null
        return due - task.remindBeforeMin * 60_000L
    }

    /**
     * The moment to hand to AlarmManager, or null when nothing should be scheduled.
     * A reminder already in the past is skipped, except within the grace period right after saving.
     */
    fun alarmTrigger(task: Task, nowMs: Long, allowRecentPast: Boolean): Long? {
        if (task.done) return null
        val remindAt = task.remindAt ?: return null
        val grace = if (allowRecentPast) RECENT_PAST_GRACE_MS else 0L
        if (remindAt < nowMs - grace) return null
        return maxOf(remindAt, nowMs + 1_000L)
    }

    /** "עוד X דקות": the task moves to now + minutes, and the reminder fires exactly then. */
    fun snoozed(task: Task, minutes: Int, now: LocalDateTime, zone: ZoneId = ZoneId.systemDefault()): Task {
        val target = now.plusMinutes(minutes.toLong()).withSecond(0).withNano(0)
        return task.copy(
            done = false,
            doneAt = null,
            dueDate = target.toLocalDate().toEpochDay(),
            dueTime = target.hour * 60 + target.minute,
            reminderOn = true,
            remindAt = target.atZone(zone).toInstant().toEpochMilli(),
        )
    }

    /** "מחר": the task moves to tomorrow at the same time of day; the reminder follows its settings. */
    fun movedToTomorrow(task: Task, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Task {
        val moved = task.copy(done = false, doneAt = null, dueDate = today.plusDays(1).toEpochDay())
        return moved.copy(remindAt = computeRemindAt(moved, zone))
    }

    fun isOverdue(task: Task, now: LocalDateTime): Boolean {
        if (task.done) return false
        val date = task.dueDate ?: return false
        val today = now.toLocalDate().toEpochDay()
        if (date < today) return true
        if (date > today) return false
        val time = task.dueTime ?: return false
        return time < now.hour * 60 + now.minute
    }
}
