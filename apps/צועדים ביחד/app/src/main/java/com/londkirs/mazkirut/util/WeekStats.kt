package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.HabitLog
import com.londkirs.mazkirut.data.model.Task
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** "השבוע במספרים" for the Friday summary. */
data class WeekSummary(
    val tasksDone: Int,
    val tasksPlanned: Int,
    val habitsDone: Int,
    val habitsPlanned: Int,
    val bestStreak: Int,
) {
    /** Share of what was planned (tasks and habits together) that got done, 0..100. */
    val percent: Int
        get() {
            val planned = tasksPlanned + habitsPlanned
            return if (planned == 0) 0 else ((tasksDone + habitsDone) * 100 / planned).coerceAtMost(100)
        }
}

object WeekStats {
    /** The week runs Sunday to Saturday; [today] is any day in it. */
    fun of(tasks: List<Task>, habits: List<Habit>, logs: List<HabitLog>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): WeekSummary {
        val sunday = today.minusDays((today.dayOfWeek.value % 7).toLong())
        val days = (0..6).map { sunday.plusDays(it.toLong()) }.filter { !it.isAfter(today) }
        val range = days.first().toEpochDay()..days.last().toEpochDay()
        fun doneDay(t: Task) = t.doneAt?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate().toEpochDay() }
        val done = tasks.count { !it.dismissed && it.done && doneDay(it)?.let { d -> d in range } == true }
        val plannedOpen = tasks.count { !it.done && it.dueDate != null && it.dueDate in range }
        val byHabit = logs.groupBy { it.habitId }.mapValues { (_, l) -> l.associate { it.day to it.status } }
        var hDone = 0
        var hPlanned = 0
        for (h in habits) for (d in days) if (HabitLogic.isScheduled(h, d)) {
            hPlanned++
            if (byHabit[h.id]?.get(d.toEpochDay()) == HabitLogic.DONE) hDone++
        }
        val best = habits.maxOfOrNull { HabitLogic.streak(it, byHabit[it.id].orEmpty(), today) } ?: 0
        return WeekSummary(done, done + plannedOpen, hDone, hPlanned, best)
    }
}
