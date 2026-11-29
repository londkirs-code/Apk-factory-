package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.Priority
import com.londkirs.mazkirut.data.model.Task
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class WidgetPicksTest {
    private val today = LocalDate.of(2026, 11, 29).toEpochDay()

    @Test fun nowOrdersByImportanceThenTime() {
        val tasks = listOf(
            Task(id = 1, title = "late", dueDate = today, dueTime = 20 * 60),
            Task(id = 2, title = "early", dueDate = today, dueTime = 8 * 60),
            Task(id = 3, title = "urgent", priority = Priority.URGENT),
            Task(id = 4, title = "tomorrow", dueDate = today + 1),
            Task(id = 5, title = "done", dueDate = today, done = true),
            Task(id = 6, title = "overdue", dueDate = today - 2),
        )
        assertEquals(listOf(3L, 6L, 2L), WidgetPicks.now(tasks, today).map { it.id })
    }

    @Test fun progressCountsTodayAndUndatedDoneToday() {
        val noon = LocalDate.ofEpochDay(today).atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()
        val tasks = listOf(
            Task(title = "a", dueDate = today, done = true, doneAt = noon),
            Task(title = "b", dueDate = today),
            Task(title = "c", done = true, doneAt = noon),
            Task(title = "d", done = true, doneAt = noon - 86_400_000L),
            Task(title = "e", dueDate = today, done = true, dismissed = true),
        )
        assertEquals(2 to 3, WidgetPicks.progress(tasks, today, ZoneOffset.UTC))
    }
}
