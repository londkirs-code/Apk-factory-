package com.londkirs.mazkirut.data.repository

import com.londkirs.mazkirut.alarm.ReminderScheduler
import com.londkirs.mazkirut.data.local.TaskDao
import com.londkirs.mazkirut.data.model.EventType
import com.londkirs.mazkirut.data.model.ListKind
import com.londkirs.mazkirut.data.model.Series
import com.londkirs.mazkirut.data.model.ShoppingHistory
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskEvent
import com.londkirs.mazkirut.data.model.TaskList
import com.londkirs.mazkirut.util.BestHour
import com.londkirs.mazkirut.util.Recurrence
import com.londkirs.mazkirut.util.TaskHistory
import com.londkirs.mazkirut.util.TaskTime
import com.londkirs.mazkirut.util.toRule
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class TaskRepository(private val dao: TaskDao, private val scheduler: ReminderScheduler) {

    /** Called when a task is marked done here (the sender of a task that came from someone gets told). */
    var onDone: (suspend (Task) -> Unit)? = null

    val tasks: Flow<List<Task>> = dao.observeTasks()
    val lists: Flow<List<TaskList>> = dao.observeLists()
    val shoppingHistory: Flow<List<ShoppingHistory>> = dao.observeHistory()
    val series: Flow<List<Series>> = dao.observeSeries()
    /** Events of the last four weeks, for "התקדמות". */
    fun recentEvents(): Flow<List<TaskEvent>> = dao.observeEventsSince(System.currentTimeMillis() - 28L * 86_400_000L)

    /** "מה קרה עם המשימה": everything logged for one task, oldest first. */
    fun eventsFor(taskId: Long): Flow<List<TaskEvent>> = dao.observeEventsFor(taskId)

    suspend fun getTask(id: Long): Task? = dao.getTask(id)
    suspend fun getList(id: Long): TaskList? = dao.getList(id)
    suspend fun getSeries(id: Long): Series? = dao.getSeries(id)

    suspend fun log(taskId: Long, type: EventType, detail: String = "") =
        dao.insertEvent(TaskEvent(taskId = taskId, type = type.name, detail = detail))

    /**
     * Saves a task and (re)schedules its reminder. Returns the saved task.
     * A new task logs CREATED; [logEdit] = true (the editor) logs EDITED with what changed.
     */
    suspend fun save(task: Task, logEdit: Boolean = false): Task {
        val before = if (task.id != 0L && logEdit) dao.getTask(task.id) else null
        val prepared = task.copy(
            title = task.title.trim(),
            note = task.note.trim(),
            reminderOn = task.reminderOn && task.dueDate != null && task.dueTime != null,
        )
        val withReminder = prepared.copy(remindAt = TaskTime.computeRemindAt(prepared))
        val saved = if (withReminder.id == 0L) {
            withReminder.copy(id = dao.insertTask(withReminder)).also { log(it.id, EventType.CREATED) }
        } else {
            dao.updateTask(withReminder)
            withReminder
        }
        if (before != null) {
            TaskHistory.changes(before, saved).takeIf { it.isNotEmpty() }?.let { log(saved.id, EventType.EDITED, it) }
        }
        scheduler.schedule(saved, allowRecentPast = true)
        return saved
    }

    private suspend fun update(task: Task, allowRecentPast: Boolean) {
        dao.updateTask(task)
        scheduler.schedule(task, allowRecentPast)
    }

    suspend fun setDone(id: Long, done: Boolean) {
        val task = dao.getTask(id) ?: return
        val updated = task.copy(
            done = done, dismissed = false, doneAt = if (done) System.currentTimeMillis() else null,
            // Done here, by me (a shared list shows who finished it).
            doneBy = null, doneByName = "",
        )
        update(updated.copy(remindAt = TaskTime.computeRemindAt(updated)), allowRecentPast = false)
        if (done) {
            log(id, EventType.DONE)
            onDone?.invoke(updated)
            task.seriesId?.let { advanceSeries(it, afterTask = task) }
        } else if (task.done) {
            log(id, EventType.REOPENED)
        }
    }

    /** "לא רלוונטי": closed without being done. */
    suspend fun dismiss(id: Long) {
        val task = dao.getTask(id) ?: return
        update(task.copy(done = true, dismissed = true, doneAt = System.currentTimeMillis(), remindAt = null), false)
        log(id, EventType.DISMISSED)
        task.seriesId?.let { advanceSeries(it, afterTask = task) }
    }

    /** Puts a task off to an exact moment (and counts the put-off). */
    suspend fun snoozeTo(id: Long, target: LocalDateTime) {
        val task = dao.getTask(id) ?: return
        update(TaskTime.movedTo(task, target), allowRecentPast = true)
        log(id, EventType.SNOOZED, target.toString())
    }

    suspend fun snoozeMinutes(id: Long, minutes: Int) = snoozeTo(id, LocalDateTime.now().plusMinutes(minutes.toLong()))
    suspend fun snoozeEvening(id: Long) = snoozeTo(id, TaskTime.eveningTarget(LocalDateTime.now()))

    /** "מחר": moves the task to tomorrow, keeping its time of day. */
    suspend fun snoozeTomorrow(id: Long) {
        val task = dao.getTask(id) ?: return
        update(TaskTime.movedToTomorrow(task, LocalDate.now()), allowRecentPast = false)
        log(id, EventType.SNOOZED, "tomorrow")
    }

    /** Keeps the task but without a date: it waits in the list. */
    suspend fun unschedule(id: Long) {
        val task = dao.getTask(id) ?: return
        update(task.copy(dueDate = null, dueTime = null, reminderOn = false, remindAt = null), false)
        log(id, EventType.UNSCHEDULED)
    }

    /**
     * "אני תקוע" -> "גדול עליי": a tiny first step reminds in 10 minutes (or nothing, if no step
     * was given), and the task itself waits for tomorrow morning.
     */
    suspend fun breakDown(id: Long, smallStep: String?) {
        val task = dao.getTask(id) ?: return
        log(id, EventType.STUCK, "big")
        val now = LocalDateTime.now()
        if (!smallStep.isNullOrBlank()) {
            val step = TaskTime.movedTo(Task(title = smallStep.trim(), listId = task.listId, alertType = task.alertType), now.plusMinutes(10))
            save(step.copy(snoozeCount = 0))
        }
        update(TaskTime.movedTo(task, TaskTime.tomorrowMorning(now)), allowRecentPast = false)
    }

    suspend fun markStuck(id: Long, reason: String) = log(id, EventType.STUCK, reason)

    /** The hour in which the user finishes the most, if known. */
    suspend fun bestHour(): Int? = BestHour.of(dao.recentDoneTimes())

    suspend fun delete(id: Long) {
        val task = dao.getTask(id)
        scheduler.cancel(id)
        dao.deleteTask(id)
        task?.seriesId?.let { advanceSeries(it, afterTask = task) }
    }

    suspend fun addList(name: String, kind: ListKind): Long =
        dao.insertList(TaskList(name = name.trim(), kind = kind.name))
    suspend fun renameList(list: TaskList, name: String) = dao.updateList(list.copy(name = name.trim()))
    suspend fun deleteList(listId: Long) {
        val list = dao.getList(listId) ?: return
        if (list.shared) {
            // Leaving a shared list: its tasks are everyone's, so they leave this phone with it.
            dao.tasksIn(listId).forEach { scheduler.cancel(it.id) }
            dao.dropSharedList(listId, leaving = true)
        } else dao.deleteListKeepingTasks(listId)
    }

    /** Removes the items already marked done from one list (null = "המשימות שלי"). */
    suspend fun clearDone(listId: Long?) = dao.deleteDoneIn(listId)

    /** "סיימתי לקנות": bought items are remembered for next time and removed from the list. */
    suspend fun finishShopping(listId: Long) = dao.finishShopping(listId, System.currentTimeMillis())

    // ---- Repeating reminders ----

    /** Saves a repeating reminder and creates its next occurrence. */
    suspend fun saveSeries(series: Series): Series {
        val clean = series.copy(title = series.title.trim(), note = series.note.trim())
        val saved = if (clean.id == 0L) clean.copy(id = dao.insertSeries(clean)) else clean.also { dao.updateSeries(it) }
        dropFutureInstances(saved.id) // titles or times may have changed
        ensureNext(saved, LocalDateTime.now())
        return saved
    }

    suspend fun pauseSeries(id: Long, until: Long) {
        val s = dao.getSeries(id) ?: return
        dao.updateSeries(s.copy(pausedUntil = until))
        dropFutureInstances(id)
    }

    suspend fun resumeSeries(id: Long) {
        val s = dao.getSeries(id) ?: return
        val resumed = s.copy(pausedUntil = null, stopped = false)
        dao.updateSeries(resumed)
        ensureNext(resumed, LocalDateTime.now())
    }

    suspend fun stopSeries(id: Long) {
        val s = dao.getSeries(id) ?: return
        dao.updateSeries(s.copy(stopped = true))
        dropFutureInstances(id)
    }

    suspend fun deleteSeries(id: Long) {
        dao.openInstances(id).forEach { scheduler.cancel(it.id); dao.deleteTask(it.id) }
        dao.deleteSeriesRow(id)
    }

    private suspend fun dropFutureInstances(seriesId: Long) {
        val now = System.currentTimeMillis()
        dao.openInstances(seriesId).filter { (TaskTime.dueMillis(it) ?: 0L) > now }.forEach {
            scheduler.cancel(it.id)
            dao.deleteTask(it.id)
        }
    }

    /** Makes sure the next occurrence after [after] exists as a task (unless stopped or paused). */
    private suspend fun ensureNext(series: Series, after: LocalDateTime) {
        val nowMs = System.currentTimeMillis()
        val paused = series.pausedUntil?.let { it > nowMs } == true
        if (series.stopped || paused) return
        val next = Recurrence.next(series.toRule(), after) ?: return
        val day = next.toLocalDate().toEpochDay()
        val minute = next.hour * 60 + next.minute
        val open = dao.openInstances(series.id)
        if (open.any { it.dueDate == day && it.dueTime == minute }) return
        // A different future occurrence is outdated (the rule changed): replace it.
        open.filter { (TaskTime.dueMillis(it) ?: 0L) > nowMs }.forEach { scheduler.cancel(it.id); dao.deleteTask(it.id) }
        save(
            Task(
                title = series.title, note = series.note, listId = series.listId,
                priority = series.priority, alertType = series.alertType,
                dueDate = day, dueTime = minute, reminderOn = true, seriesId = series.id,
                // The same occurrence gets the same id on every phone, so two phones that both line it up
                // end up with one task, not two.
                syncId = (series.syncId ?: dao.getSeries(series.id)?.syncId)?.let { "$it@$day:$minute" },
            )
        )
    }

    /** After an occurrence was reminded, done, put aside or deleted: line up the next one. */
    suspend fun advanceSeries(seriesId: Long, afterTask: Task) {
        val series = dao.getSeries(seriesId) ?: return
        val due = TaskTime.dueMillis(afterTask)
        val after = maxOf(
            LocalDateTime.now(),
            due?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneId.systemDefault()) } ?: LocalDateTime.now(),
        )
        ensureNext(series, after)
    }

    /** When an occurrence rings, an older one that was never done is replaced by it. */
    suspend fun onOccurrenceReminded(task: Task) {
        val seriesId = task.seriesId ?: return
        val due = TaskTime.dueMillis(task) ?: return
        dao.openInstances(seriesId)
            .filter { it.id != task.id && (TaskTime.dueMillis(it) ?: Long.MAX_VALUE) < due }
            .forEach { scheduler.cancel(it.id); dao.deleteTask(it.id) }
        advanceSeries(seriesId, task)
    }

    /** Re-registers every future reminder (after boot, update or a permission change). */
    suspend fun rescheduleAll() {
        val now = LocalDateTime.now()
        dao.activeSeries().forEach { ensureNext(it, now) }
        dao.pendingReminders().forEach { scheduler.schedule(it, allowRecentPast = false) }
    }
}
