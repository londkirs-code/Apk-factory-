package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.Priority
import com.londkirs.mazkirut.data.model.Task
import java.time.Instant
import java.time.ZoneId

/** What the home-screen widgets show. Pure Kotlin, unit-tested. */
object WidgetPicks {
    /**
     * "דחוף עכשיו": open tasks due today or earlier, and urgent tasks with no date.
     * Most important first, then the earliest.
     */
    fun now(tasks: List<Task>, today: Long, limit: Int = 3): List<Task> =
        tasks.asSequence()
            .filter { !it.done }
            .filter { (it.dueDate != null && it.dueDate <= today) || (it.dueDate == null && it.priority == Priority.URGENT) }
            .sortedWith(
                compareByDescending<Task> { it.priority }
                    .thenBy { it.dueDate ?: today }
                    .thenBy { it.dueTime ?: 24 * 60 }
                    .thenBy { it.createdAt }
            )
            .take(limit)
            .toList()

    /** Today's progress: (done, total). Counts today's tasks and undated ones finished today. */
    fun progress(tasks: List<Task>, today: Long, zone: ZoneId = ZoneId.systemDefault()): Pair<Int, Int> {
        fun doneToday(t: Task) = t.doneAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate().toEpochDay() == today } == true
        val counted = tasks.filter { !it.dismissed && (it.dueDate == today || (it.dueDate == null && it.done && doneToday(it))) }
        return counted.count { it.done } to counted.size
    }
}
