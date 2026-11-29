package com.londkirs.mazkirut.data.repository

import com.londkirs.mazkirut.alarm.ReminderScheduler
import com.londkirs.mazkirut.data.local.TaskDao
import com.londkirs.mazkirut.data.model.ListKind
import com.londkirs.mazkirut.data.model.ShoppingHistory
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList
import com.londkirs.mazkirut.util.TaskTime
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalDateTime

class TaskRepository(private val dao: TaskDao, private val scheduler: ReminderScheduler) {

    val tasks: Flow<List<Task>> = dao.observeTasks()
    val lists: Flow<List<TaskList>> = dao.observeLists()
    val shoppingHistory: Flow<List<ShoppingHistory>> = dao.observeHistory()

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
        val updated = TaskTime.snoozed(task, minutes, LocalDateTime.now())
        dao.updateTask(updated)
        scheduler.schedule(updated, allowRecentPast = true)
    }

    /** "מחר": moves the task to tomorrow, keeping its time of day. */
    suspend fun snoozeTomorrow(id: Long) {
        val task = dao.getTask(id) ?: return
        val updated = TaskTime.movedToTomorrow(task, LocalDate.now())
        dao.updateTask(updated)
        scheduler.schedule(updated, allowRecentPast = false)
    }

    suspend fun delete(id: Long) {
        scheduler.cancel(id)
        dao.deleteTask(id)
    }

    suspend fun addList(name: String, kind: ListKind): Long =
        dao.insertList(TaskList(name = name.trim(), kind = kind.name))
    suspend fun renameList(list: TaskList, name: String) = dao.updateList(list.copy(name = name.trim()))
    suspend fun deleteList(listId: Long) = dao.deleteListKeepingTasks(listId)

    /** Removes the items already marked done from one list (null = "המשימות שלי"). */
    suspend fun clearDone(listId: Long?) = dao.deleteDoneIn(listId)

    /** "סיימתי לקנות": bought items are remembered for next time and removed from the list. */
    suspend fun finishShopping(listId: Long) = dao.finishShopping(listId, System.currentTimeMillis())

    /** Re-registers every future reminder (after boot, update or a permission change). */
    suspend fun rescheduleAll() {
        dao.pendingReminders().forEach { scheduler.schedule(it, allowRecentPast = false) }
    }
}
