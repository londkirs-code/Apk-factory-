package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.HabitFrequency
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Day status of a habit. */
enum class HabitDay { DONE, SKIPPED, MISSED, PENDING, OFF }

/** When habits are due, their streaks, and their surprise times. Pure Kotlin, unit-tested. */
object HabitLogic {
    const val DONE = "DONE"
    const val SKIP = "SKIP"

    fun frequency(h: Habit) = HabitFrequency.entries.firstOrNull { it.name == h.frequency } ?: HabitFrequency.DAILY

    fun isScheduled(h: Habit, day: LocalDate): Boolean = when (frequency(h)) {
        HabitFrequency.DAYS -> h.daysMask and RepeatRule.bit(day.dayOfWeek) != 0
        else -> true
    }

    /** The surprise minute for a RANDOM habit on a given day: stable for that day, inside the window. */
    fun randomMinute(h: Habit, day: LocalDate): Int {
        val span = (h.windowEnd - h.windowStart).coerceAtLeast(1)
        val seed = (h.id * 1_000_003L + day.toEpochDay() * 7_919L) and 0x7fffffff
        return h.windowStart + (seed % span).toInt()
    }

    /** Reminder minute on a day, or null when this habit does not remind. */
    fun reminderMinute(h: Habit, day: LocalDate): Int? = when (frequency(h)) {
        HabitFrequency.RANDOM -> randomMinute(h, day)
        else -> h.timeMinutes
    }

    /** The next reminder after [now], looking up to two weeks ahead (null = none). */
    fun nextReminder(h: Habit, now: LocalDateTime, doneDays: Set<Long> = emptySet()): LocalDateTime? {
        for (i in 0..14) {
            val day = now.toLocalDate().plusDays(i.toLong())
            if (!isScheduled(h, day) || day.toEpochDay() in doneDays) continue
            val m = reminderMinute(h, day) ?: return null
            val at = day.atTime(LocalTime.of(m / 60, m % 60))
            if (at.isAfter(now)) return at
        }
        return null
    }

    /**
     * Consecutive scheduled days done, counting back from today (today counts only if done).
     * One "לא היום" a week keeps the streak; a second one in the same week ends it.
     */
    fun streak(h: Habit, logs: Map<Long, String>, today: LocalDate): Int {
        var count = 0
        var day = today
        if (logs[today.toEpochDay()] == null) day = today.minusDays(1)
        val skipsByWeek = mutableMapOf<Long, Int>()
        for (i in 0 until 400) {
            if (isScheduled(h, day)) {
                when (logs[day.toEpochDay()]) {
                    DONE -> count++
                    SKIP -> {
                        val week = weekOf(day)
                        val n = (skipsByWeek[week] ?: 0) + 1
                        skipsByWeek[week] = n
                        if (n > 1) return count
                    }
                    else -> return count
                }
            }
            day = day.minusDays(1)
        }
        return count
    }

    /** Whether "לא היום" this week would still keep the streak. */
    fun skipAvailable(logs: Map<Long, String>, today: LocalDate): Boolean {
        val week = weekOf(today)
        return logs.none { (d, s) -> s == SKIP && weekOf(LocalDate.ofEpochDay(d)) == week && d != today.toEpochDay() }
    }

    private fun weekOf(day: LocalDate): Long {
        val sunday = day.minusDays((day.dayOfWeek.value % 7).toLong())
        return sunday.toEpochDay()
    }

    /** Status of each of the last [days] days, oldest first (for the little dots). */
    fun recent(h: Habit, logs: Map<Long, String>, today: LocalDate, days: Int = 7): List<HabitDay> =
        (days - 1 downTo 0).map { back ->
            val d = today.minusDays(back.toLong())
            when {
                !isScheduled(h, d) -> HabitDay.OFF
                logs[d.toEpochDay()] == DONE -> HabitDay.DONE
                logs[d.toEpochDay()] == SKIP -> HabitDay.SKIPPED
                back == 0 -> HabitDay.PENDING
                else -> HabitDay.MISSED
            }
        }

    fun describe(h: Habit): String {
        val days = listOf("א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ש׳")
        return when (frequency(h)) {
            HabitFrequency.DAILY -> "כל יום" + (h.timeMinutes?.let { " ב־" + Format.time(it) } ?: "")
            HabitFrequency.DAYS -> "בימים " + (0..6).filter { h.daysMask and (1 shl it) != 0 }.joinToString(", ") { days[it] } +
                (h.timeMinutes?.let { " ב־" + Format.time(it) } ?: "")
            HabitFrequency.RANDOM -> "מדי פעם, בין ${Format.time(h.windowStart)} ל־${Format.time(h.windowEnd)}"
        }
    }
}
