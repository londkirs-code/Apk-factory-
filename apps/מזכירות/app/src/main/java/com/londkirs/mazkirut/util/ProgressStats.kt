package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.EventType
import com.londkirs.mazkirut.data.model.TaskEvent
import java.time.Instant
import java.time.ZoneId

/** "התקדמות": how reminders went in the last weeks. */
data class ProgressReport(
    val reminded: Int,
    val doneOnTime: Int,
    val snoozes: Int,
    val noAnswer: Int,
    /** Hour of the day with the most put-offs, if any. */
    val snoozeHour: Int?,
    /** Reason key -> count ("big", "unclear", "no_time", "not_important"). */
    val stuckReasons: Map<String, Int>,
    /** Task id -> times put off, most first (top 5). */
    val mostSnoozed: List<Pair<Long, Int>>,
    /** Typical minutes from the reminder to "done" (median), if known. */
    val typicalMinutesToDone: Int?,
    /** Hour of the day with the most completions. */
    val doneHour: Int?,
)

object ProgressStats {
    /** A reminder counts as "on time" when the task was done within an hour, without a put-off. */
    fun of(events: List<TaskEvent>, zone: ZoneId = ZoneId.systemDefault()): ProgressReport {
        val byTask = events.groupBy { it.taskId }
        var onTime = 0
        var noAnswer = 0
        val delays = mutableListOf<Long>()
        for ((_, list) in byTask) {
            val sorted = list.sortedBy { it.at }
            val reminded = sorted.firstOrNull { it.type == EventType.REMINDED.name } ?: continue
            val after = sorted.filter { it.at >= reminded.at }
            val done = after.firstOrNull { it.type == EventType.DONE.name }
            val snoozed = after.any { it.type == EventType.SNOOZED.name }
            when {
                done != null && !snoozed && done.at - reminded.at <= 60 * 60_000L -> onTime++
                done == null && after.none { it.type == EventType.SNOOZED.name || it.type == EventType.DISMISSED.name } -> noAnswer++
            }
            if (done != null) delays += (done.at - reminded.at) / 60_000L
        }
        fun hourOf(ms: Long) = Instant.ofEpochMilli(ms).atZone(zone).hour
        fun topHour(times: List<Long>): Int? =
            times.groupingBy { hourOf(it) }.eachCount().maxByOrNull { it.value }?.key
        val snoozeEvents = events.filter { it.type == EventType.SNOOZED.name }
        val stuck = events.filter { it.type == EventType.STUCK.name }.groupingBy { it.detail }.eachCount()
        val most = snoozeEvents.groupingBy { it.taskId }.eachCount().entries
            .sortedByDescending { it.value }.take(5).map { it.key to it.value }
        val median = delays.sorted().let { if (it.isEmpty()) null else it[it.size / 2].toInt() }
        return ProgressReport(
            reminded = events.count { it.type == EventType.REMINDED.name },
            doneOnTime = onTime,
            snoozes = snoozeEvents.size,
            noAnswer = noAnswer,
            snoozeHour = topHour(snoozeEvents.map { it.at }),
            stuckReasons = stuck,
            mostSnoozed = most,
            typicalMinutesToDone = median,
            doneHour = topHour(events.filter { it.type == EventType.DONE.name }.map { it.at }),
        )
    }

    fun reasonLabel(key: String) = when (key) {
        "big" -> "גדול עליי"
        "unclear" -> "לא ברור"
        "no_time" -> "אין זמן"
        "not_important" -> "לא חשוב"
        else -> key
    }
}
