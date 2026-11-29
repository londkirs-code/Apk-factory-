package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.EventType
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class TaskHistoryTest {
    private val today = LocalDate.of(2026, 11, 29)
    private val zone = ZoneOffset.UTC
    private val task = Task(id = 7, title = "לקנות חלב", createdAt = 1_000)

    private fun ev(type: EventType, at: Long, detail: String = "") = TaskEvent(id = at, taskId = 7, type = type.name, at = at, detail = detail)

    @Test
    fun oldTaskGetsCreatedLineFromCreatedAt() {
        val lines = TaskHistory.lines(task, listOf(ev(EventType.DONE, 5_000)), today, zone)
        assertEquals(listOf("נוצרה", "בוצעה"), lines.map { it.text })
        assertEquals(1_000L, lines.first().at)
    }

    @Test
    fun noDuplicateCreatedWhenLogged() {
        val lines = TaskHistory.lines(task, listOf(ev(EventType.CREATED, 1_000)), today, zone)
        assertEquals(1, lines.size)
    }

    @Test
    fun snoozeTargetsAreReadable() {
        assertEquals("נדחתה למחר", TaskHistory.describe(ev(EventType.SNOOZED, 1, "tomorrow"), today, zone)!!.text)
        assertEquals("נדחתה להיום ב-18:30", TaskHistory.describe(ev(EventType.SNOOZED, 1, "2026-11-29T18:30"), today, zone)!!.text)
    }

    @Test
    fun editDescribesWhatChanged() {
        val after = task.copy(title = "לקנות חלב וביצים", dueDate = today.plusDays(1).toEpochDay(), dueTime = 9 * 60)
        val detail = TaskHistory.changes(task, after)
        assertEquals("המועד שונה למחר ב-09:00, ושונו גם הכותרת", TaskHistory.describe(ev(EventType.EDITED, 1, detail), today, zone)!!.text)
        assertEquals("", TaskHistory.changes(task, task))
        assertEquals("הוסר המועד", TaskHistory.describe(ev(EventType.EDITED, 1, TaskHistory.changes(after, task.copy(title = after.title))), today, zone)!!.text)
    }

    @Test
    fun unknownTypeIsSkipped() {
        assertNull(TaskHistory.describe(TaskEvent(taskId = 7, type = "SOMETHING_NEW", at = 1), today, zone))
    }
}
