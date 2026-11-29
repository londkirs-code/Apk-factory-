package com.londkirs.mazkirut.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HebrewCalendarTest {
    private fun check(g: LocalDate, h: HebrewDate) {
        assertEquals(h, HebrewCalendar.fromGregorian(g))
        assertEquals(g, HebrewCalendar.toGregorian(h))
    }

    @Test
    fun knownDates() {
        check(LocalDate.of(2026, 9, 12), HebrewDate(5787, 7, 1)) // Rosh Hashana
        check(LocalDate.of(2026, 4, 2), HebrewDate(5786, 1, 15)) // Pesach
        check(LocalDate.of(2026, 12, 5), HebrewDate(5787, 9, 25)) // Chanukah
        check(LocalDate.of(2025, 10, 2), HebrewDate(5786, 7, 10)) // Yom Kippur
        check(LocalDate.of(2024, 3, 11), HebrewDate(5784, 13, 1)) // 1 Adar II, leap year
        check(LocalDate.of(2000, 1, 1), HebrewDate(5760, 10, 23))
    }

    @Test
    fun leapYears() {
        assertTrue(HebrewCalendar.isLeap(5784))
        assertFalse(HebrewCalendar.isLeap(5786))
        assertTrue(HebrewCalendar.isLeap(5787))
    }

    @Test
    fun adarInLeapAndCommonYears() {
        // Purim (14 Adar) in a common year, and in a leap year it falls in Adar II.
        assertEquals(LocalDate.of(2026, 3, 3), HebrewCalendar.occurrence(5786, 12, 14))
        assertEquals(LocalDate.of(2024, 3, 24), HebrewCalendar.occurrence(5784, 12, 14))
    }

    @Test
    fun hebrewLetters() {
        assertEquals("ט״ו", HebrewCalendar.gematria(15))
        assertEquals("ט״ז", HebrewCalendar.gematria(16))
        assertEquals("א׳", HebrewCalendar.gematria(1))
        assertEquals("תשפ״ז", HebrewCalendar.gematria(5787))
        assertEquals("כ״ה בכסלו תשפ״ז", HebrewCalendar.format(HebrewDate(5787, 9, 25)))
    }
}
