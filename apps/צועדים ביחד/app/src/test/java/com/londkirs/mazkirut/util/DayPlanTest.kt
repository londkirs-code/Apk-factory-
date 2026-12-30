package com.londkirs.mazkirut.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DayPlanTest {
    @Test
    fun buildsBlocksFromAnswers() {
        val blocks = DayPlan.build(DayAnswers(wake = 6 * 60 + 30, leave = 7 * 60 + 30, back = 16 * 60 + 30, commute = 30, bed = 23 * 60))
        val work = blocks.first { it.title == "עבודה" }
        assertEquals(8 * 60, work.startMinute)
        assertEquals(16 * 60, work.endMinute)
        assertTrue(blocks.any { it.title == "שינה" && it.startMinute == 23 * 60 })
    }

    @Test
    fun timelineFindsFreeGaps() {
        val blocks = DayPlan.build(DayAnswers(worksOutside = false, wake = 7 * 60, bed = 23 * 60))
        val free = DayPlan.timeline(blocks).filterIsInstance<Segment.Free>()
        // 07:30-19:00 and 19:45-23:00 are free.
        assertEquals(7 * 60 + 30, free.first().start)
        assertEquals(19 * 60, free.first().end)
        assertEquals(23 * 60, free.last().end)
    }

    @Test
    fun fitPutsTasksIntoGapsAfterNow() {
        val gaps = listOf(Segment.Free(9 * 60, 10 * 60), Segment.Free(14 * 60, 15 * 60))
        assertEquals(listOf(9 * 60 + 15, 14 * 60, 14 * 60 + 30), DayPlan.fit(gaps, 3, from = 9 * 60 + 12))
        // A task already at 14:00-14:30 is skipped over.
        assertEquals(listOf(14 * 60 + 30), DayPlan.fit(gaps.drop(1), 1, from = 0, taken = listOf(14 * 60..14 * 60 + 30)))
    }
}
