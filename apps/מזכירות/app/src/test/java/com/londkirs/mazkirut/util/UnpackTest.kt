package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.DrawerSection
import com.londkirs.mazkirut.data.model.Priority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class UnpackTest {
    private val now = LocalDateTime.of(2026, 11, 29, 10, 0)

    @Test fun splitsSentencesAndJoiners() {
        assertEquals(listOf("להתקשר לאמא", "לשלם חשמל", "לקנות חלב"), Unpack.split("להתקשר לאמא. לשלם חשמל וגם לקנות חלב"))
    }

    @Test fun shoppingBecomesSeparateItems() {
        val items = Unpack.offline("לקנות חלב, ביצים ולחם", now)
        assertEquals(listOf("חלב", "ביצים", "לחם"), items.map { it.title })
        assertTrue(items.all { it.type == ItemType.SHOPPING && it.autoSave })
    }

    @Test fun debtGoesToTheDrawer() {
        val item = Unpack.offline("משה חייב לי 50 על הפיצה", now).single()
        assertEquals(ItemType.PERSON, item.type)
        assertEquals("משה", item.person)
        assertEquals(50.0, item.amount!!, 0.001)
        assertEquals(DrawerSection.DEBT, item.drawerSection)
    }

    @Test fun rememberThatIsInformation() {
        val item = Unpack.offline("תזכור שהקוד של השער 1234", now).single()
        assertEquals(ItemType.INFO, item.type)
        assertEquals("הקוד של השער 1234", item.title)
    }

    @Test fun taskWithFillerAndUrgency() {
        val item = Unpack.offline("אני צריך להתקשר לרופא מחר דחוף", now).single()
        assertEquals(ItemType.TASK, item.type)
        assertTrue(item.title.startsWith("להתקשר לרופא"))
        assertEquals(now.toLocalDate().plusDays(1).toEpochDay(), item.dueDate)
        assertEquals(Priority.URGENT, item.priority)
    }

    @Test fun vagueThoughtWaitsForReview() {
        val item = Unpack.offline("משהו עם הרכב", now).single()
        assertEquals(ItemType.NOTE, item.type)
        assertFalse(item.autoSave)
    }

    @Test fun readsGeminiAnswer() {
        val json = """
            {"transcript": "מחר בתשע לשלוח את הדוח, וכל יום בשמונה כדור",
             "items": [
               {"type": "TASK", "title": "לשלוח את הדוח", "importance": 4, "due_at": "2026-11-30T09:00", "confidence": 0.9},
               {"type": "REPEAT", "title": "לקחת כדור", "importance": 3, "repeat_times": ["08:00", "20:00"], "repeat_days": [0, 2], "confidence": 0.85},
               {"type": "PERSON", "title": "להחזיר", "person_name": "דני", "amount": -30, "importance": 3, "confidence": 0.6, "clarifying_question": "על מה?"},
               {"type": "BOGUS", "title": "x", "importance": 3, "confidence": 1}
             ]}
        """.trimIndent()
        val (transcript, items) = Unpack.parse(json)
        assertTrue(transcript.startsWith("מחר"))
        assertEquals(3, items.size)
        val task = items[0]
        assertEquals(LocalDate.of(2026, 11, 30).toEpochDay(), task.dueDate)
        assertEquals(9 * 60, task.dueTime)
        assertEquals(Priority.IMPORTANT, task.priority)
        assertTrue(task.autoSave)
        val rep = items[1]
        assertEquals(listOf(8 * 60, 20 * 60), rep.repeatTimes)
        assertEquals(0b101, rep.repeatDays)
        assertEquals(RepeatKind.WEEKLY, rep.rule(0).kind)
        val person = items[2]
        assertEquals(-30.0, person.amount!!, 0.001)
        assertFalse(person.autoSave)
        assertNull(task.question)
    }
}
