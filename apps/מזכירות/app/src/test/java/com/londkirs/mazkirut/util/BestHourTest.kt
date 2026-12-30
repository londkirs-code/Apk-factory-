package com.londkirs.mazkirut.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class BestHourTest {
    private val zone = ZoneId.of("Asia/Jerusalem")
    private fun at(h: Int, day: Long = 0) = LocalDate.of(2026, 11, 1).plusDays(day).atTime(h, 15).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun needsEnoughData() {
        assertNull(BestHour.of(listOf(at(9), at(9)), zone))
    }

    @Test
    fun picksTheBusiestHour() {
        val times = listOf(at(9), at(17, 1), at(17, 2), at(17, 3), at(21, 4), at(9, 5))
        assertEquals(17, BestHour.of(times, zone))
    }
}
