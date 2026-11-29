package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.HabitFrequency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class HabitLogicTest {
    private val today = LocalDate.of(2026, 12, 3) // Thursday
    private val daily = Habit(id = 1, title = "הליכה", timeMinutes = 8 * 60)

    private fun logs(vararg pairs: Pair<Int, String>) = pairs.associate { (back, s) -> today.minusDays(back.toLong()).toEpochDay() to s }

    @Test
    fun streakCountsConsecutiveDoneDays() {
        val l = logs(0 to HabitLogic.DONE, 1 to HabitLogic.DONE, 2 to HabitLogic.DONE, 4 to HabitLogic.DONE)
        assertEquals(3, HabitLogic.streak(daily, l, today))
    }

    @Test
    fun todayNotDoneYetDoesNotBreakTheStreak() {
        val l = logs(1 to HabitLogic.DONE, 2 to HabitLogic.DONE)
        assertEquals(2, HabitLogic.streak(daily, l, today))
    }

    @Test
    fun oneSkipAWeekKeepsTheStreakASecondEndsIt() {
        val oneSkip = logs(0 to HabitLogic.DONE, 1 to HabitLogic.SKIP, 2 to HabitLogic.DONE)
        assertEquals(2, HabitLogic.streak(daily, oneSkip, today))
        val twoSkips = logs(0 to HabitLogic.DONE, 1 to HabitLogic.SKIP, 2 to HabitLogic.SKIP, 3 to HabitLogic.DONE)
        assertEquals(1, HabitLogic.streak(daily, twoSkips, today))
        assertFalse(HabitLogic.skipAvailable(oneSkip, today))
        assertTrue(HabitLogic.skipAvailable(logs(0 to HabitLogic.DONE), today))
    }

    @Test
    fun daysHabitIgnoresOtherDays() {
        val mask = RepeatRule.bit(DayOfWeek.SUNDAY) or RepeatRule.bit(DayOfWeek.THURSDAY)
        val h = daily.copy(frequency = HabitFrequency.DAYS.name, daysMask = mask)
        // Thursday (today) and last Sunday done; Monday-Wednesday are not scheduled.
        val l = logs(0 to HabitLogic.DONE, 4 to HabitLogic.DONE)
        assertEquals(2, HabitLogic.streak(h, l, today))
    }

    @Test
    fun randomTimeIsInsideTheWindowAndStable() {
        val h = Habit(id = 7, title = "מחמאה", frequency = HabitFrequency.RANDOM.name, windowStart = 10 * 60, windowEnd = 18 * 60)
        val m = HabitLogic.randomMinute(h, today)
        assertTrue(m in 600 until 1080)
        assertEquals(m, HabitLogic.randomMinute(h, today))
    }

    @Test
    fun nextReminderSkipsDoneDays() {
        val now = today.atTime(7, 0)
        assertEquals(today.atTime(8, 0), HabitLogic.nextReminder(daily, now))
        assertEquals(today.plusDays(1).atTime(8, 0), HabitLogic.nextReminder(daily, now, setOf(today.toEpochDay())))
    }
}
