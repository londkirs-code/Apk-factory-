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

    @Test
    fun repeatingPhrases() {
        val daily = QuickParse.repeat("כל יום ב-8 לקחת כדור", now)!!
        assertEquals("לקחת כדור", daily.title)
        assertEquals(RepeatKind.DAILY, daily.rule.kind)
        assertEquals(listOf(8 * 60), daily.rule.times)

        val weekly = QuickParse.repeat("לקחת כדור כל ראשון ורביעי ב-19:30", now)!!
        assertEquals("לקחת כדור", weekly.title)
        assertEquals(RepeatKind.WEEKLY, weekly.rule.kind)
        assertEquals((1 shl 0) or (1 shl 3), weekly.rule.daysMask)
        assertEquals(listOf(19 * 60 + 30), weekly.rule.times)

        val monthly = QuickParse.repeat("לשלם ארנונה כל חודש ב-10 לחודש", now)!!
        assertEquals("לשלם ארנונה", monthly.title)
        assertEquals(RepeatKind.MONTHLY, monthly.rule.kind)
        assertEquals(10, monthly.rule.dayOfMonth)
        assertEquals(listOf(8 * 60), monthly.rule.times)

        val evening = QuickParse.repeat("כל ערב לקרוא", now)!!
        assertEquals(listOf(20 * 60), evening.rule.times)

        val every3 = QuickParse.repeat("להשקות עציצים כל 3 ימים", now)!!
        assertEquals(3, every3.rule.interval)
        assertEquals("להשקות עציצים", every3.title)
    }

    @Test
    fun notRepeating() {
        assertNull(QuickParse.repeat("לקנות מתנה לנועה", now))
        assertNull(QuickParse.repeat("לאכול כל הלחם", now)) // "כל" without a repeat word
    }
}
