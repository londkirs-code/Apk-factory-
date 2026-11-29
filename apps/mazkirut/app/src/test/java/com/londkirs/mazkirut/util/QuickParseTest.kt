package com.londkirs.mazkirut.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class QuickParseTest {
    private val today = LocalDate.of(2026, 11, 29)
    private val now = today.atTime(10, 0)

    @Test
    fun plainTextStaysAsIs() {
        val p = QuickParse.task("לקנות מתנה לנועה", now)
        assertEquals("לקנות מתנה לנועה", p.title)
        assertNull(p.dueDate)
        assertNull(p.dueTime)
    }

    @Test
    fun tomorrowWithClockTime() {
        val p = QuickParse.task("להתקשר לרופא מחר 17:30", now)
        assertEquals("להתקשר לרופא", p.title)
        assertEquals(today.plusDays(1).toEpochDay(), p.dueDate)
        assertEquals(17 * 60 + 30, p.dueTime)
    }

    @Test
    fun hourWithPrefix() {
        val p = QuickParse.task("פגישה בשעה 9 מחרתיים", now)
        assertEquals("פגישה", p.title)
        assertEquals(today.plusDays(2).toEpochDay(), p.dueDate)
        assertEquals(9 * 60, p.dueTime)

        val q = QuickParse.task("אימון ב-18", now)
        assertEquals("אימון", q.title)
        assertEquals(today.toEpochDay(), q.dueDate)
        assertEquals(18 * 60, q.dueTime)
    }

    @Test
    fun timeAlreadyPassedMeansTomorrow() {
        val p = QuickParse.task("תרופה 08:00", now)
        assertEquals(today.plusDays(1).toEpochDay(), p.dueDate)
        assertEquals(8 * 60, p.dueTime)
    }

    @Test
    fun todayAndTonight() {
        assertEquals(today.toEpochDay(), QuickParse.task("כביסה היום", now).dueDate)
        val evening = QuickParse.task("להוציא זבל הערב", now)
        assertEquals("להוציא זבל", evening.title)
        assertEquals(20 * 60, evening.dueTime)
    }

    @Test
    fun wordsInsideOtherWordsAreNotDates() {
        // "מחרוזת" contains "מחר" but is not a date.
        val p = QuickParse.task("לתקן מחרוזת", now)
        assertEquals("לתקן מחרוזת", p.title)
        assertNull(p.dueDate)
    }

    @Test
    fun onlyADateWordKeepsTheText() {
        val p = QuickParse.task("מחר", now)
        assertEquals("מחר", p.title)
        assertNull(p.dueDate)
    }

    @Test
    fun shoppingQuantities() {
        assertEquals(ParsedItem("חלב", "2"), QuickParse.shopping("2 חלב"))
        assertEquals(ParsedItem("חלב", "3"), QuickParse.shopping("חלב 3"))
        assertEquals(ParsedItem("ביצים", "2"), QuickParse.shopping("ביצים x2"))
        assertEquals(ParsedItem("עגבניות", "1 ק״ג"), QuickParse.shopping("1 ק״ג עגבניות"))
        assertEquals(ParsedItem("לחם", ""), QuickParse.shopping("  לחם "))
    }
}
