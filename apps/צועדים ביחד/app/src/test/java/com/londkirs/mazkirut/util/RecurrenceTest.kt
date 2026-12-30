package com.londkirs.mazkirut.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class RecurrenceTest {
    private val start = LocalDate.of(2026, 11, 29) // Sunday
    private fun at(d: LocalDate, h: Int, m: Int = 0) = d.atTime(h, m)

    @Test
    fun dailyWithTwoTimes() {
        val rule = RepeatRule(RepeatKind.DAILY, times = listOf(20 * 60, 8 * 60), startDay = start.toEpochDay())
        assertEquals(at(start, 8), Recurrence.next(rule, at(start, 7)))
        assertEquals(at(start, 20), Recurrence.next(rule, at(start, 8)))
        assertEquals(at(start.plusDays(1), 8), Recurrence.next(rule, at(start, 21)))
    }

    @Test
    fun everyThreeDays() {
        val rule = RepeatRule(RepeatKind.DAILY, interval = 3, startDay = start.toEpochDay())
        assertEquals(at(start.plusDays(3), 8), Recurrence.next(rule, at(start, 9)))
    }

    @Test
    fun sundayAndWednesday() {
        val mask = RepeatRule.bit(DayOfWeek.SUNDAY) or RepeatRule.bit(DayOfWeek.WEDNESDAY)
        val rule = RepeatRule(RepeatKind.WEEKLY, daysMask = mask, times = listOf(19 * 60 + 30), startDay = start.toEpochDay())
        assertEquals(at(start.plusDays(3), 19, 30), Recurrence.next(rule, at(start, 20))) // Wednesday
        assertEquals(at(start.plusDays(7), 19, 30), Recurrence.next(rule, at(start.plusDays(3), 20))) // next Sunday
        assertEquals("בימים א׳, ד׳ ב־19:30", Recurrence.describe(rule))
    }

    @Test
    fun everyOtherWeek() {
        val rule = RepeatRule(RepeatKind.WEEKLY, interval = 2, daysMask = RepeatRule.bit(DayOfWeek.MONDAY), startDay = start.toEpochDay())
        assertEquals(at(start.plusDays(1), 8), Recurrence.next(rule, at(start, 9)))
        assertEquals(at(start.plusDays(15), 8), Recurrence.next(rule, at(start.plusDays(1), 9)))
    }

    @Test
    fun monthlyOn31stFallsOnLastDay() {
        val rule = RepeatRule(RepeatKind.MONTHLY, dayOfMonth = 31, startDay = start.toEpochDay())
        assertEquals(at(LocalDate.of(2026, 11, 30), 8), Recurrence.next(rule, at(start, 9)))
        assertEquals(at(LocalDate.of(2026, 12, 31), 8), Recurrence.next(rule, at(LocalDate.of(2026, 11, 30), 9)))
    }

    @Test
    fun hebrewYearlyBirthday() {
        // 14 Adar: Purim 5787 falls in Adar II (leap year) = 2027-03-23.
        val rule = RepeatRule(RepeatKind.HEBREW_YEARLY, hebrewMonth = 12, hebrewDay = 14, times = listOf(9 * 60), startDay = start.toEpochDay())
        assertEquals(LocalDateTime.of(2027, 3, 23, 9, 0), Recurrence.next(rule, at(start, 9)))
    }

    @Test
    fun skipShabbatAndEndDate() {
        val rule = RepeatRule(
            RepeatKind.DAILY, startDay = start.toEpochDay(),
            skipShabbat = true, endDay = start.plusDays(7).toEpochDay(),
        )
        val friday = start.plusDays(5)
        assertEquals(at(start.plusDays(7), 8), Recurrence.next(rule, at(friday, 9))) // skips Saturday
        assertNull(Recurrence.next(rule, at(start.plusDays(7), 9)))
    }
}
