package com.londkirs.mazkirut.util

import java.time.LocalDate
import java.time.LocalDateTime

/** Day boundary and quiet-hours rules. Pure Kotlin, unit-tested. */
object DayClock {
    /**
     * Which calendar day counts as "today". For someone who goes to bed after midnight,
     * 01:30 still belongs to the previous day when [dayEndsHour] is 2 or more.
     */
    fun logicalToday(now: LocalDateTime, dayEndsHour: Int): LocalDate =
        if (now.hour < dayEndsHour) now.toLocalDate().minusDays(1) else now.toLocalDate()

    /** Whether [minuteOfDay] falls in a quiet window [start, end), which may cross midnight. */
    fun inWindow(minuteOfDay: Int, start: Int, end: Int): Boolean = when {
        start == end -> false
        start < end -> minuteOfDay in start until end
        else -> minuteOfDay >= start || minuteOfDay < end
    }
}
