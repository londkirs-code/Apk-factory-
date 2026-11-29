package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class TaskTimeTest {
    private val zone = ZoneId.of("Asia/Jerusalem")
    private val today = LocalDate.of(2026, 11, 29)

    private fun task(
        date: LocalDate? = today,
        minutes: Int? = 14 * 60 + 30,
        reminderOn: Boolean = true,
        before: Int = 0,
        done: Boolean = false,
    ) = Task(
        id = 1, title = "לקנות חלב", dueDate = date?.toEpochDay(), dueTime = minutes,
        reminderOn = reminderOn, remindBeforeMin = before, done = done,
    )

    private fun millis(dateTime: LocalDateTime) = dateTime.atZone(zone).toInstant().toEpochMilli()

    @Test
    fun remindAtIsDueTimeMinusMinutesBefore() {
        val due = millis(today.atTime(14, 30))
        assertEquals(due, TaskTime.computeRemindAt(task(), zone))
        assertEquals(due - 15 * 60_000L, TaskTime.computeRemindAt(task(before = 15), zone))
        assertEquals(due - 24 * 60 * 60_000L, TaskTime.computeRemindAt(task(before = 1440), zone))
    }

    @Test
    fun noReminderWithoutDateTimeOrWhenOffOrDone() {
        assertNull(TaskTime.computeRemindAt(task(minutes = null), zone))
        assertNull(TaskTime.computeRemindAt(task(date = null), zone))
        assertNull(TaskTime.computeRemindAt(task(reminderOn = false), zone))
        assertNull(TaskTime.computeRemindAt(task(done = true), zone))
    }

    @Test
    fun alarmTriggerSkipsPastRemindersExceptRightAfterSaving() {
        val now = millis(today.atTime(14, 30, 30))
        val justNow = task().copy(remindAt = millis(today.atTime(14, 30)))
        // Saved in the same minute: still fires (one second from now).
        assertEquals(now + 1_000L, TaskTime.alarmTrigger(justNow, now, allowRecentPast = true))
        // Re-registering after boot must not fire it again.
        assertNull(TaskTime.alarmTrigger(justNow, now, allowRecentPast = false))
        val future = task().copy(remindAt = now + 3_600_000L)
        assertEquals(now + 3_600_000L, TaskTime.alarmTrigger(future, now, allowRecentPast = false))
        assertNull(TaskTime.alarmTrigger(future.copy(done = true), now, allowRecentPast = false))
        assertNull(TaskTime.alarmTrigger(future.copy(remindAt = null), now, allowRecentPast = true))
    }

    @Test
    fun snoozeTenMinutesMovesTaskAndRemindsExactlyThen() {
        val now = today.atTime(23, 55, 42)
        val snoozed = TaskTime.snoozed(task(before = 30, done = true), 10, now, zone)
        // Crosses midnight: moves to tomorrow 00:05.
        assertEquals(today.plusDays(1).toEpochDay(), snoozed.dueDate)
        assertEquals(5, snoozed.dueTime)
        assertTrue(snoozed.reminderOn)
        assertFalse(snoozed.done)
        assertEquals(millis(today.plusDays(1).atTime(0, 5)), snoozed.remindAt)
    }

    @Test
    fun tomorrowKeepsTimeAndReminderOffset() {
        val moved = TaskTime.movedToTomorrow(task(before = 15), today, zone)
        assertEquals(today.plusDays(1).toEpochDay(), moved.dueDate)
        assertEquals(14 * 60 + 30, moved.dueTime)
        assertEquals(millis(today.plusDays(1).atTime(14, 15)), moved.remindAt)

        val noDate = TaskTime.movedToTomorrow(task(date = null, minutes = null, reminderOn = false), today, zone)
        assertEquals(today.plusDays(1).toEpochDay(), noDate.dueDate)
        assertNull(noDate.remindAt)
    }

    @Test
    fun overdueRules() {
        val now = today.atTime(15, 0)
        assertTrue(TaskTime.isOverdue(task(), now)) // today 14:30
        assertFalse(TaskTime.isOverdue(task(minutes = 16 * 60), now))
        assertFalse(TaskTime.isOverdue(task(minutes = null), now)) // all-day today is not late yet
        assertTrue(TaskTime.isOverdue(task(date = today.minusDays(1), minutes = null), now))
        assertFalse(TaskTime.isOverdue(task(date = today.minusDays(1), done = true), now))
        assertFalse(TaskTime.isOverdue(task(date = null), now))
    }
}
