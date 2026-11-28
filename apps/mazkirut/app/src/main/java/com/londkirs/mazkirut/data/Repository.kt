package com.londkirs.mazkirut.data

import com.londkirs.mazkirut.reminders.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class Repository(private val dao: TaskDao, private val scheduler: ReminderScheduler) {

    val tasks: Flow<List<Task>> = dao.observeTasks()
    val lists: Flow<List<TaskList>> = dao.observeLists()

    suspend fun getTask(id: Long): Task? = dao.getTask(id)
    suspend fun getList(id: Long): TaskList? = dao.getList(id)

    /** Saves a task and (re)schedules its reminder. Returns the saved task. */
    suspend fun save(task: Task): Task {
        val prepared = task.copy(
            title = task.title.trim(),
            note = task.note.trim(),
            reminderOn = task.reminderOn && task.dueDate != null && task.dueTime != null,
        )
        val withReminder = prepared.copy(remindAt = TaskTime.computeRemindAt(prepared))
        val saved = if (withReminder.id == 0L) {
            withReminder.copy(id = dao.insertTask(withReminder))
        } else {
            dao.updateTask(withReminder)
            withReminder
        }
        scheduler.schedule(saved, allowRecentPast = true)
        return saved
    }

    suspend fun setDone(id: Long, done: Boolean) {
        val task = dao.getTask(id) ?: return
        val updated = task.copy(
            done = done,
            doneAt = if (done) System.currentTimeMillis() else null,
        )
        val withReminder = updated.copy(remindAt = TaskTime.computeRemindAt(updated))
        dao.updateTask(withReminder)
        scheduler.schedule(withReminder, allowRecentPast = false)
    }

    /** "עוד X דקות": moves the task to now + minutes and reminds exactly then. */
    suspend fun snoozeMinutes(id: Long, minutes: Int) {
        val task = dao.getTask(id) ?: return
        val target = LocalDateTime.now().plusMinutes(minutes.toLong()).withSecond(0).withNano(0)
        val updated = task.copy(
            done = false,
            doneAt = null,
            dueDate = target.toLocalDate().toEpochDay(),
            dueTime = target.hour * 60 + target.minute,
            reminderOn = true,
            remindAt = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
        )
        dao.updateTask(updated)
        scheduler.schedule(updated, allowRecentPast = true)
    }

    /** "מחר": moves the task to tomorrow, keeping its time of day. */
    suspend fun snoozeTomorrow(id: Long) {
        val task = dao.getTask(id) ?: return
        val updated = task.copy(
            done = false,
            doneAt = null,
            dueDate = LocalDate.now().plusDays(1).toEpochDay(),
        )
        val withReminder = updated.copy(remindAt = TaskTime.computeRemindAt(updated))
        dao.updateTask(withReminder)
        scheduler.schedule(withReminder, allowRecentPast = false)
    }

    suspend fun delete(id: Long) {
        scheduler.cancel(id)
        dao.deleteTask(id)
    }

    suspend fun addList(name: String): Long = dao.insertList(TaskList(name = name.trim()))
    suspend fun renameList(list: TaskList, name: String) = dao.updateList(list.copy(name = name.trim()))
    suspend fun deleteList(listId: Long) = dao.deleteListKeepingTasks(listId)

    /** Re-registers every future reminder (after boot, update or a permission change). */
    suspend fun rescheduleAll() {
        dao.pendingReminders().forEach { scheduler.schedule(it, allowRecentPast = false) }
    }
}
