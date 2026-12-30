package com.londkirs.mazkirut.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

enum class RepeatKind { DAILY, WEEKLY, MONTHLY, YEARLY, HEBREW_YEARLY }

/**
 * A repeating reminder. [daysMask]: bit 0 = Sunday ... bit 6 = Saturday (WEEKLY).
 * [interval]: every N days / weeks / months. [times]: minutes of the day, at least one.
 */
data class RepeatRule(
    val kind: RepeatKind,
    val interval: Int = 1,
    val daysMask: Int = 0,
    val dayOfMonth: Int = 1,
    val month: Int = 1,
    val hebrewMonth: Int = 7,
    val hebrewDay: Int = 1,
    val times: List<Int> = listOf(8 * 60),
    val startDay: Long,
    val endDay: Long? = null,
    val skipShabbat: Boolean = false,
) {
    companion object {
        fun bit(day: DayOfWeek): Int = 1 shl (day.value % 7) // Sunday -> 0 ... Saturday -> 6
        const val WEEKDAYS_SUN_THU = 0b0011111
        const val ALL_DAYS = 0b1111111
    }
}

/** Next occurrences and Hebrew descriptions of repeat rules. Pure Kotlin, unit-tested. */
object Recurrence {
    private const val SEARCH_DAYS = 3 * 366 + 2

    fun matches(rule: RepeatRule, day: LocalDate): Boolean {
        val epoch = day.toEpochDay()
        if (epoch < rule.startDay) return false
        if (rule.endDay != null && epoch > rule.endDay) return false
        if (rule.skipShabbat && day.dayOfWeek == DayOfWeek.SATURDAY) return false
        val start = LocalDate.ofEpochDay(rule.startDay)
        val n = rule.interval.coerceAtLeast(1)
        return when (rule.kind) {
            RepeatKind.DAILY -> (epoch - rule.startDay) % n == 0L
            RepeatKind.WEEKLY -> {
                if (rule.daysMask and RepeatRule.bit(day.dayOfWeek) == 0) return false
                // Weeks counted from the Sunday of the start week.
                val startSunday = start.minusDays((start.dayOfWeek.value % 7).toLong())
                val weeks = ChronoUnit.DAYS.between(startSunday, day) / 7
                weeks % n == 0L
            }
            RepeatKind.MONTHLY -> {
                val target = minOf(rule.dayOfMonth, day.lengthOfMonth())
                if (day.dayOfMonth != target) return false
                val months = ChronoUnit.MONTHS.between(start.withDayOfMonth(1), day.withDayOfMonth(1))
                months % n == 0L
            }
            RepeatKind.YEARLY -> {
                if (day.monthValue != rule.month) return false
                day.dayOfMonth == minOf(rule.dayOfMonth, day.lengthOfMonth())
            }
            RepeatKind.HEBREW_YEARLY -> {
                val hebrewYear = HebrewCalendar.fromGregorian(day).year
                HebrewCalendar.occurrence(hebrewYear, rule.hebrewMonth, rule.hebrewDay) == day
            }
        }
    }

    /** The first occurrence strictly after [after], or null if the rule has ended. */
    fun next(rule: RepeatRule, after: LocalDateTime): LocalDateTime? {
        val times = rule.times.distinct().sorted().ifEmpty { listOf(8 * 60) }
        var day = after.toLocalDate()
        repeat(SEARCH_DAYS) {
            if (matches(rule, day)) {
                for (t in times) {
                    val at = day.atTime(LocalTime.of(t / 60, t % 60))
                    if (at.isAfter(after)) return at
                }
            }
            day = day.plusDays(1)
            if (rule.endDay != null && day.toEpochDay() > rule.endDay) return null
        }
        return null
    }

    private val dayLetters = listOf("א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ש׳")

    private fun timesText(times: List<Int>): String =
        times.sorted().joinToString(", ") { "%02d:%02d".format(it / 60, it % 60) }

    /** "כל יום ב־08:00", "בימים א׳, ד׳ ב־19:30", "כל שנה ב־י״ד באדר ב־09:00". */
    fun describe(rule: RepeatRule): String {
        val at = " ב־" + timesText(rule.times)
        val base = when (rule.kind) {
            RepeatKind.DAILY -> if (rule.interval <= 1) "כל יום" else "כל ${rule.interval} ימים"
            RepeatKind.WEEKLY -> {
                val days = (0..6).filter { rule.daysMask and (1 shl it) != 0 }
                val list = when (rule.daysMask) {
                    RepeatRule.ALL_DAYS -> "כל יום"
                    RepeatRule.WEEKDAYS_SUN_THU -> "בימים א׳–ה׳"
                    else -> (if (days.size == 1) "ביום " else "בימים ") + days.joinToString(", ") { dayLetters[it] }
                }
                if (rule.interval <= 1) list else "$list, כל ${rule.interval} שבועות"
            }
            RepeatKind.MONTHLY -> (if (rule.interval <= 1) "כל חודש" else "כל ${rule.interval} חודשים") + " ב־${rule.dayOfMonth}"
            RepeatKind.YEARLY -> "כל שנה ב־${rule.dayOfMonth}/${rule.month}"
            RepeatKind.HEBREW_YEARLY ->
                "כל שנה ב־${HebrewCalendar.gematria(rule.hebrewDay)} ב${HebrewCalendar.monthNameGeneric(rule.hebrewMonth)}"
        }
        val skip = if (rule.skipShabbat) " · לא בשבת" else ""
        val end = rule.endDay?.let { " · עד " + LocalDate.ofEpochDay(it).let { d -> "${d.dayOfMonth}/${d.monthValue}" } } ?: ""
        return base + at + skip + end
    }
}
