package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.HabitLog
import com.londkirs.mazkirut.data.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class TaskExtrasTest {
    @Test
    fun emojiGuesses() {
        assertEquals("💊", TaskEmoji.guess("לקחת כדור"))
        assertEquals("🧾", TaskEmoji.guess("לשלם ארנונה"))
        assertEquals("🎂", TaskEmoji.guess("יום הולדת לנועה"))
        assertEquals("🦷", TaskEmoji.guess("תור לרופא שיניים"))
        assertEquals("", TaskEmoji.guess("xyz"))
    }

    @Test
    fun actionsFromWords() {
        assertEquals(TaskAction(ActionKind.CALL, "אמא"), TaskActions.detect("להתקשר לאמא בקשר לשבת"))
        assertEquals(TaskAction(ActionKind.WHATSAPP, "דני"), TaskActions.detect("לשלוח וואטסאפ לדני"))
        assertEquals(TaskAction(ActionKind.SMS, "יוסי"), TaskActions.detect("לשלוח הודעה ליוסי מחר"))
        assertEquals(TaskAction(ActionKind.NAVIGATE, "סניף הדואר"), TaskActions.detect("לנסוע לסניף הדואר"))
        assertEquals(ActionKind.WEB, TaskActions.detect("לקרוא את www.example.com")?.kind)
        assertNull(TaskActions.detect("לקנות חלב"))
        assertEquals("972501234567", TaskActions.whatsappNumber("050-123-4567"))
    }

    @Test
    fun weekNumbers() {
        val zone = ZoneId.of("Asia/Jerusalem")
        val friday = LocalDate.of(2026, 12, 4)
        val ms = friday.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val tasks = listOf(
            Task(id = 1, title = "a", done = true, doneAt = ms),
            Task(id = 2, title = "b", dueDate = friday.toEpochDay()),
            Task(id = 3, title = "c", done = true, dismissed = true, doneAt = ms),
        )
        val h = Habit(id = 1, title = "h")
        val logs = (0..5).map { HabitLog(1, friday.minusDays(it.toLong()).toEpochDay(), HabitLogic.DONE) }
        val w = WeekStats.of(tasks, listOf(h), logs, friday, zone)
        assertEquals(1, w.tasksDone)
        assertEquals(2, w.tasksPlanned)
        assertEquals(6, w.habitsDone) // Sunday to Friday
        assertEquals(6, w.habitsPlanned)
        assertEquals(87, w.percent) // 7 of 8
        assertEquals(6, w.bestStreak)
    }
}
