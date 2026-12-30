package com.londkirs.mazkirut.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EncourageTest {

    @Test
    fun dailyLineIsStableAndChangesAcrossDays() {
        val d = LocalDate.of(2026, 11, 29)
        assertEquals(Encourage.ofDay(d), Encourage.ofDay(d))
        val week = (0L until 7L).map { Encourage.ofDay(d.plusDays(it)) }.toSet()
        assertTrue("expected variety in a week, got $week", week.size >= 5)
    }

    @Test
    fun momentPriorities() {
        // Last task of the day wins over everything.
        assertEquals(Encourage.Moment.ALL_DONE_TODAY, Encourage.momentOf(snoozeCount = 3, wasDueToday = true, openTodayAfter = 0, doneTodayBefore = 2))
        assertEquals(Encourage.Moment.WAS_STUCK, Encourage.momentOf(2, true, 1, 0))
        assertEquals(Encourage.Moment.FIRST_TODAY, Encourage.momentOf(0, false, 4, 0))
        assertEquals(Encourage.Moment.DONE, Encourage.momentOf(0, true, 2, 1))
        // A single task finished with nothing done before is "first", not "all done".
        assertEquals(Encourage.Moment.FIRST_TODAY, Encourage.momentOf(0, true, 0, 0))
    }

    @Test
    fun negativeSeedsAreSafe() {
        Encourage.Moment.entries.forEach { m -> assertTrue(Encourage.forMoment(m, -17).isNotBlank()) }
    }
}
