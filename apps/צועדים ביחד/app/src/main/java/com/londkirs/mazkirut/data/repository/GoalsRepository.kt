package com.londkirs.mazkirut.data.repository

import com.londkirs.mazkirut.alarm.HabitScheduler
import com.londkirs.mazkirut.data.local.GoalsDao
import com.londkirs.mazkirut.data.model.DayBlock
import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.HabitLog
import com.londkirs.mazkirut.data.model.Track
import com.londkirs.mazkirut.util.DayAnswers
import com.londkirs.mazkirut.util.DayPlan
import com.londkirs.mazkirut.util.HabitLogic
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalDateTime

/** Habits, goal paths ("מסלולים") and the daily schedule. */
class GoalsRepository(private val dao: GoalsDao, private val scheduler: HabitScheduler) {
    val habits: Flow<List<Habit>> = dao.observeHabits()
    val tracks: Flow<List<Track>> = dao.observeTracks()
    val blocks: Flow<List<DayBlock>> = dao.observeBlocks()
    val projects: Flow<List<com.londkirs.mazkirut.data.model.Project>> = dao.observeProjects()

    suspend fun saveProject(p: com.londkirs.mazkirut.data.model.Project): Long =
        if (p.id == 0L) dao.insertProject(p.copy(title = p.title.trim(), goal = p.goal.trim())) else p.id.also { dao.updateProject(p) }

    suspend fun deleteProjectRow(id: Long) = dao.deleteProjectRow(id)

    /** Logs of the last ~2 months (enough for streaks and weekly numbers). */
    fun recentLogs(): Flow<List<HabitLog>> = dao.observeLogs(LocalDate.now().minusDays(60).toEpochDay())

    suspend fun saveHabit(habit: Habit): Habit {
        val clean = habit.copy(title = habit.title.trim())
        val saved = if (clean.id == 0L) clean.copy(id = dao.insertHabit(clean)) else clean.also { dao.updateHabit(it) }
        reschedule(saved)
        return saved
    }

    suspend fun deleteHabit(id: Long) {
        scheduler.cancel(id)
        dao.deleteHabit(id)
    }

    suspend fun archiveHabit(habit: Habit) {
        scheduler.cancel(habit.id)
        dao.updateHabit(habit.copy(archived = true))
    }

    /** "עשיתי" / "לא היום" / undo for one day. */
    suspend fun mark(habitId: Long, day: LocalDate, status: String?) {
        if (status == null) dao.clearLog(habitId, day.toEpochDay())
        else dao.putLog(HabitLog(habitId, day.toEpochDay(), status))
        dao.getHabit(habitId)?.let { reschedule(it) }
    }

    suspend fun reschedule(habit: Habit) {
        val today = LocalDate.now().toEpochDay()
        val doneToday = dao.logsFor(habit.id, today).filter { it.day == today }.map { it.day }.toSet()
        val next = if (habit.archived) null else HabitLogic.nextReminder(habit, LocalDateTime.now(), doneToday)
        scheduler.schedule(habit, next)
    }

    suspend fun rescheduleAll() = dao.activeHabits().forEach { reschedule(it) }

    suspend fun getHabit(id: Long) = dao.getHabit(id)

    suspend fun saveTrack(track: Track): Long =
        if (track.id == 0L) dao.insertTrack(track.copy(title = track.title.trim(), why = track.why.trim()))
        else track.id.also { dao.updateTrack(track) }

    suspend fun deleteTrack(id: Long) {
        dao.detachHabits(id)
        dao.deleteTrack(id)
    }

    /** A ready-made path: the goal and its habits in one go. */
    suspend fun addTemplate(template: PathTemplate) {
        val trackId = dao.insertTrack(Track(title = template.title, why = template.why))
        template.habits.forEach { saveHabit(it.copy(trackId = trackId)) }
    }

    // ---- Daily schedule ----

    suspend fun buildSchedule(answers: DayAnswers) {
        dao.clearBlocks()
        DayPlan.build(answers).forEach { dao.insertBlock(it) }
    }

    suspend fun saveBlock(block: DayBlock) {
        if (block.id == 0L) dao.insertBlock(block) else dao.updateBlock(block)
    }

    suspend fun deleteBlock(id: Long) = dao.deleteBlock(id)
    suspend fun clearSchedule() = dao.clearBlocks()
}

/** A ready-made goal path with its habits. */
data class PathTemplate(val emoji: String, val title: String, val why: String, val habits: List<Habit>)

object PathTemplates {
    private fun daily(title: String, minute: Int?) = Habit(title = title, timeMinutes = minute)
    private fun random(title: String, from: Int, to: Int) =
        Habit(title = title, frequency = "RANDOM", windowStart = from, windowEnd = to)

    val all = listOf(
        PathTemplate("🏃", "להיות בכושר", "יותר כוח ואנרגיה ליום־יום", listOf(
            daily("הליכה של 10 דקות", 8 * 60 + 30), daily("10 כפיפות בטן או שכיבות סמיכה", 20 * 60),
        )),
        PathTemplate("😴", "לישון טוב יותר", "לקום רענן", listOf(
            daily("בלי מסך חצי שעה לפני השינה", 22 * 60 + 30), daily("להיות במיטה עד 23:00", 22 * 60 + 50),
        )),
        PathTemplate("🧘", "פחות לחץ", "יום רגוע יותר", listOf(
            random("שלוש נשימות עמוקות", 10 * 60, 18 * 60), daily("לכתוב דבר אחד טוב שקרה היום", 21 * 60),
        )),
        PathTemplate("💧", "לשתות מספיק", "פחות עייפות וכאבי ראש", listOf(
            daily("כוס מים בבוקר", 8 * 60), daily("כוס מים בצהריים", 13 * 60), daily("כוס מים אחר הצהריים", 16 * 60),
        )),
        PathTemplate("❤️", "קרוב למשפחה", "שהאנשים הקרובים ירגישו שאני שם", listOf(
            Habit(title = "להתקשר להורים", frequency = "DAYS", daysMask = 0b0100001, timeMinutes = 19 * 60),
            random("מחמאה או חיבוק לאדם קרוב", 16 * 60, 21 * 60),
        )),
        PathTemplate("📖", "לימוד יומי", "להתקדם קצת כל יום", listOf(
            daily("לימוד של רבע שעה", 21 * 60 + 30),
        )),
    )
}
