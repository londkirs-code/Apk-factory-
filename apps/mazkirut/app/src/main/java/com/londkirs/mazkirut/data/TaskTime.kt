package com.londkirs.mazkirut.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Pure date/time helpers for tasks, kept free of Android types. */
object TaskTime {
    fun dueMillis(task: Task, zone: ZoneId = ZoneId.systemDefault()): Long? {
        val date = task.dueDate ?: return null
        val minutes = task.dueTime ?: return null
        return LocalDateTime.of(LocalDate.ofEpochDay(date), LocalTime.of(minutes / 60, minutes % 60))
            .atZone(zone).toInstant().toEpochMilli()
    }

    /** When the reminder should fire, according to the task's own settings. */
    fun computeRemindAt(task: Task, zone: ZoneId = ZoneId.systemDefault()): Long? {
        if (!task.reminderOn || task.done) return null
        val due = dueMillis(task, zone) ?: return null
        return due - task.remindBeforeMin * 60_000L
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

    fun minutesOf(time: LocalTime): Int = time.hour * 60 + time.minute
}
