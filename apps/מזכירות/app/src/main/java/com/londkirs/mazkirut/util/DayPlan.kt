package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.BlockKind
import com.londkirs.mazkirut.data.model.DayBlock

/** Answers to the short "סדר יום" interview. Minutes of the day; null = not relevant. */
data class DayAnswers(
    val wake: Int = 7 * 60,
    val worksOutside: Boolean = true,
    val workDays: Int = RepeatRule.WEEKDAYS_SUN_THU,
    val leave: Int = 8 * 60,
    val back: Int = 17 * 60,
    val commute: Int = 30,
    val pickup: Int? = null,
    val prayers: Boolean = false,
    val bed: Int = 23 * 60,
)

/** One piece of a day's timeline: a fixed block, a task at its time, or free time. */
sealed interface Segment {
    val start: Int
    val end: Int
    data class Fixed(val block: DayBlock) : Segment { override val start get() = block.startMinute; override val end get() = block.endMinute }
    data class Free(override val start: Int, override val end: Int) : Segment
}

/** Builds a daily schedule from the interview and finds free time in it. Pure Kotlin, unit-tested. */
object DayPlan {
    private const val ALL = 0b1111111

    fun build(a: DayAnswers): List<DayBlock> {
        val blocks = mutableListOf<DayBlock>()
        fun add(title: String, kind: BlockKind, from: Int, to: Int, days: Int = ALL) {
            if (to > from) blocks += DayBlock(title = title, kind = kind.name, startMinute = from, endMinute = to, daysMask = days)
        }
        add("קימה", BlockKind.WAKE, a.wake, a.wake + 30)
        if (a.prayers) add("שחרית", BlockKind.PRAYER, a.wake + 30, a.wake + 75)
        if (a.worksOutside) {
            add("דרך לעבודה", BlockKind.COMMUTE, a.leave, a.leave + a.commute, a.workDays)
            add("עבודה", BlockKind.WORK, a.leave + a.commute, a.back - a.commute, a.workDays)
            add("דרך הביתה", BlockKind.COMMUTE, a.back - a.commute, a.back, a.workDays)
        }
        a.pickup?.let { add("איסוף", BlockKind.KIDS, it, it + 30) }
        add("ארוחת ערב", BlockKind.MEAL, 19 * 60, 19 * 60 + 45)
        if (a.prayers) add("מנחה וערבית", BlockKind.PRAYER, 18 * 60, 18 * 60 + 40)
        add("שינה", BlockKind.SLEEP, a.bed, 24 * 60)
        return blocks.sortedBy { it.startMinute }
    }

    fun blocksOn(blocks: List<DayBlock>, dayMask: Int): List<DayBlock> =
        blocks.filter { it.daysMask and dayMask != 0 }.sortedBy { it.startMinute }

    /**
     * The day from wake-up to bedtime as fixed blocks and free gaps (at least [minFree] minutes).
     * Overlapping blocks are merged when finding gaps.
     */
    fun timeline(blocksToday: List<DayBlock>, minFree: Int = 15): List<Segment> {
        if (blocksToday.isEmpty()) return emptyList()
        val sorted = blocksToday.sortedBy { it.startMinute }
        val dayStart = sorted.firstOrNull { BlockKind.from(it.kind) == BlockKind.WAKE }?.startMinute ?: sorted.first().startMinute
        val dayEnd = sorted.lastOrNull { BlockKind.from(it.kind) == BlockKind.SLEEP }?.startMinute ?: sorted.maxOf { it.endMinute }
        val out = mutableListOf<Segment>()
        var cursor = dayStart
        for (b in sorted) {
            if (b.startMinute - cursor >= minFree && cursor < dayEnd) out += Segment.Free(cursor, minOf(b.startMinute, dayEnd))
            out += Segment.Fixed(b)
            cursor = maxOf(cursor, b.endMinute)
        }
        return out
    }

    /**
     * Places tasks (each [duration] minutes) one after another into the free gaps after [from],
     * skipping [taken] minutes already used. Returns the start minute for each task that fit.
     */
    fun fit(gaps: List<Segment.Free>, count: Int, from: Int, duration: Int = 30, taken: List<IntRange> = emptyList()): List<Int> {
        val result = mutableListOf<Int>()
        for (gap in gaps) {
            var t = maxOf(gap.start, roundUp(from))
            while (result.size < count && t + duration <= gap.end) {
                val clash = taken.firstOrNull { t < it.last && it.first < t + duration }
                if (clash != null) { t = roundUp(clash.last); continue }
                result += t
                t += duration
            }
            if (result.size == count) break
        }
        return result
    }

    private fun roundUp(m: Int, step: Int = 5) = ((m + step - 1) / step) * step
}
