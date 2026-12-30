package com.londkirs.mazkirut.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.abs

class ZmanimTest {
    private val zone = ZoneId.of("Asia/Jerusalem")
    private val jerusalem = Places.default

    private fun near(expected: LocalTime, actual: LocalTime?, minutes: Int = 4) {
        val diff = abs(expected.toSecondOfDay() - actual!!.toSecondOfDay()) / 60
        assertTrue("expected about $expected, got $actual", diff <= minutes)
    }

    @Test
    fun jerusalemSummerAndWinter() {
        near(LocalTime.of(5, 33), Zmanim.sunrise(LocalDate.of(2026, 6, 21), jerusalem, zone))
        near(LocalTime.of(19, 48), Zmanim.sunset(LocalDate.of(2026, 6, 21), jerusalem, zone))
        near(LocalTime.of(6, 36), Zmanim.sunrise(LocalDate.of(2026, 12, 21), jerusalem, zone))
        near(LocalTime.of(16, 41), Zmanim.sunset(LocalDate.of(2026, 12, 21), jerusalem, zone))
    }

    @Test
    fun orderOfTheDay() {
        val d = Zmanim.day(LocalDate.of(2026, 12, 4), jerusalem, zone)
        val order = listOf(d.alot, d.sunrise, d.shmaMga, d.shmaGra, d.tfilaGra, d.chatzot, d.minchaGedola, d.plag, d.candles, d.sunset, d.tzeit)
        order.zipWithNext().forEach { (a, b) -> assertTrue("$a before $b", a!!.isBefore(b)) }
        // Jerusalem lights candles 40 minutes before sunset.
        assertEquals(40L, java.time.Duration.between(d.candles, d.sunset).toMinutes())
    }

    @Test
    fun hebrewDateTurnsAtSunset() {
        val day = LocalDate.of(2026, 12, 4)
        assertEquals(day, Zmanim.hebrewDayOf(LocalDateTime.of(day, LocalTime.of(12, 0)), jerusalem, zone))
        assertEquals(day.plusDays(1), Zmanim.hebrewDayOf(LocalDateTime.of(day, LocalTime.of(18, 0)), jerusalem, zone))
    }
}
