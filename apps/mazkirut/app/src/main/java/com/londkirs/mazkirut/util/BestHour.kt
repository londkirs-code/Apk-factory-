package com.londkirs.mazkirut.util

import java.time.Instant
import java.time.ZoneId

/** The hour of the day in which the user finishes the most tasks (for "להעביר ל־17:00"). */
object BestHour {
    /** Null until there are at least [minSamples] completions. Ties go to the earlier hour. */
    fun of(doneTimes: List<Long>, zone: ZoneId = ZoneId.systemDefault(), minSamples: Int = 5): Int? {
        if (doneTimes.size < minSamples) return null
        val counts = IntArray(24)
        doneTimes.forEach { counts[Instant.ofEpochMilli(it).atZone(zone).hour]++ }
        var best = 0
        for (h in 1..23) if (counts[h] > counts[best]) best = h
        return best
    }
}
