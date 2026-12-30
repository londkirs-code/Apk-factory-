package com.londkirs.mazkirut.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class HolidaysTest {
    private val zone = ZoneId.of("Asia/Jerusalem")
    private val place = Places.default

    @Test
    fun holidaysInIsraelAndAbroad() {
        assertEquals("ראש השנה", Holidays.yomTov(LocalDate.of(2026, 9, 12), false))
        assertEquals("פסח", Holidays.yomTov(LocalDate.of(2026, 4, 2), false))
        assertNull(Holidays.yomTov(LocalDate.of(2026, 4, 3), false))
        assertEquals("פסח", Holidays.yomTov(LocalDate.of(2026, 4, 3), true))
        assertEquals("יום כיפור", Holidays.yomTov(LocalDate.of(2025, 10, 2), false))
    }

    @Test
    fun shabbatQuietWindow() {
        val friday = LocalDate.of(2026, 12, 4)
        assertFalse(Holidays.quietNow(friday.atTime(12, 0), place, zone, false))
        assertTrue(Holidays.quietNow(friday.atTime(16, 30), place, zone, false)) // after candle lighting (~15:54)
        assertTrue(Holidays.quietNow(friday.plusDays(1).atTime(12, 0), place, zone, false))
        assertFalse(Holidays.quietNow(friday.plusDays(1).atTime(18, 0), place, zone, false)) // after nightfall
        val end = Holidays.quietEnds(friday.atTime(17, 0), place, zone, false)
        assertEquals(friday.plusDays(1), end.toLocalDate())
        assertTrue(end.toLocalTime().isAfter(java.time.LocalTime.of(16, 50)))
    }

    @Test
    fun roshHashanaFollowedByShabbatIsOneLongQuiet() {
        // 5787: Rosh Hashana on Sat-Sun 12-13.9.2026; quiet from Friday evening to Sunday night.
        val end = Holidays.quietEnds(LocalDateTime.of(2026, 9, 11, 19, 0), place, zone, false)
        assertEquals(LocalDate.of(2026, 9, 13), end.toLocalDate())
    }
}
