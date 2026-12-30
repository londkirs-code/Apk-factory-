package com.londkirs.mazkirut.data.local

import com.londkirs.mazkirut.data.model.Series
import com.londkirs.mazkirut.data.model.ShoppingHistory
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskEvent
import com.londkirs.mazkirut.data.model.TaskList
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class TaskDao {
    @Query("SELECT * FROM tasks")
    abstract fun observeTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    abstract suspend fun getTask(id: Long): Task?

    @Query("SELECT * FROM tasks WHERE done = 0 AND remindAt IS NOT NULL")
    abstract suspend fun pendingReminders(): List<Task>

    @Insert
    abstract suspend fun insertTask(task: Task): Long

    @Update
    abstract suspend fun updateTask(task: Task)

    @Query("DELETE FROM tasks WHERE id = :id")
    abstract suspend fun deleteTask(id: Long)

    @Query("SELECT * FROM lists ORDER BY createdAt")
    abstract fun observeLists(): Flow<List<TaskList>>

    @Query("SELECT * FROM lists WHERE id = :id")
    abstract suspend fun getList(id: Long): TaskList?

    @Insert
    abstract suspend fun insertList(list: TaskList): Long

    @Update
    abstract suspend fun updateList(list: TaskList)

    @Query("UPDATE tasks SET listId = NULL WHERE listId = :listId")
    abstract suspend fun detachTasksFromList(listId: Long)

    @Query("DELETE FROM lists WHERE id = :listId")
    abstract suspend fun deleteListRow(listId: Long)

    /** Deletes a list; its tasks stay, without a list. */
    @Transaction
    open suspend fun deleteListKeepingTasks(listId: Long) {
        detachTasksFromList(listId)
        deleteListRow(listId)
    }

    /** Done items of one list (listId null = "המשימות שלי"). */
    @Query("SELECT * FROM tasks WHERE done = 1 AND ((:listId IS NULL AND listId IS NULL) OR listId = :listId)")
    abstract suspend fun doneIn(listId: Long?): List<Task>

    @Query("DELETE FROM tasks WHERE done = 1 AND ((:listId IS NULL AND listId IS NULL) OR listId = :listId)")
    abstract suspend fun deleteDoneIn(listId: Long?)

    @Query("SELECT * FROM shopping_history ORDER BY count DESC, lastAt DESC LIMIT 40")
    abstract fun observeHistory(): Flow<List<ShoppingHistory>>

    @Query("SELECT * FROM shopping_history WHERE name = :name")
    abstract suspend fun getHistory(name: String): ShoppingHistory?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun putHistory(item: ShoppingHistory)

    /** "סיימתי לקנות": remember what was bought, then clear it from the list. */
    @Transaction
    open suspend fun finishShopping(listId: Long, now: Long) {
        doneIn(listId).forEach { item ->
            val key = item.title.trim()
            val old = getHistory(key)
            putHistory(ShoppingHistory(key, (old?.count ?: 0) + 1, now))
        }
        deleteDoneIn(listId)
    }

    // ---- Repeating reminders ----

    @Query("SELECT * FROM series ORDER BY createdAt")
    abstract fun observeSeries(): Flow<List<Series>>

    @Query("SELECT * FROM series WHERE stopped = 0")
    abstract suspend fun activeSeries(): List<Series>

    @Query("SELECT * FROM series WHERE id = :id")
    abstract suspend fun getSeries(id: Long): Series?

    @Insert
    abstract suspend fun insertSeries(series: Series): Long

    @Update
    abstract suspend fun updateSeries(series: Series)

    @Query("DELETE FROM series WHERE id = :id")
    abstract suspend fun deleteSeriesRow(id: Long)

    /** Occurrences of a series that were not done yet. */
    @Query("SELECT * FROM tasks WHERE seriesId = :seriesId AND done = 0")
    abstract suspend fun openInstances(seriesId: Long): List<Task>

    // ---- Event log ----

    @Insert
    abstract suspend fun insertEvent(event: TaskEvent)

    @Query("SELECT * FROM task_events WHERE at >= :since ORDER BY at")
    abstract suspend fun eventsSince(since: Long): List<TaskEvent>

    @Query("SELECT doneAt FROM tasks WHERE doneAt IS NOT NULL AND dismissed = 0 ORDER BY doneAt DESC LIMIT 200")
    abstract suspend fun recentDoneTimes(): List<Long>

    @Query("SELECT * FROM task_events WHERE at >= :since")
    abstract fun observeEventsSince(since: Long): Flow<List<TaskEvent>>

    @Query("SELECT * FROM task_events WHERE taskId = :taskId ORDER BY at, id")
    abstract fun observeEventsFor(taskId: Long): Flow<List<TaskEvent>>

    // ---- Shared lists ----

    @Query("SELECT * FROM tasks WHERE listId = :listId")
    abstract suspend fun tasksIn(listId: Long): List<Task>

    @Query("DELETE FROM shared_refs WHERE syncId IN (SELECT syncId FROM tasks WHERE listId = :listId)")
    abstract suspend fun forgetSharedRefsIn(listId: Long)

    @Query("DELETE FROM tasks WHERE listId = :listId")
    abstract suspend fun deleteTasksIn(listId: Long)

    @Query("DELETE FROM sync_tombstones WHERE syncId IN (:ids)")
    abstract suspend fun forgetTombstones(ids: List<String>)

    /**
     * A shared list goes away here with its tasks (they belong to everyone in it, so they are not kept or deleted
     * for the others). [leaving] = I chose to leave: the list's own tombstone stays, so the sync tells the others.
     */
    @Transaction
    open suspend fun dropSharedList(listId: Long, leaving: Boolean = false) {
        val list = getList(listId) ?: return
        val ids = tasksIn(listId).mapNotNull { it.syncId }
        forgetSharedRefsIn(listId)
        deleteTasksIn(listId)
        if (ids.isNotEmpty()) forgetTombstones(ids)
        deleteListRow(listId)
        if (!leaving) list.syncId?.let { forgetTombstones(listOf(it)) }
    }

    @Query("DELETE FROM tasks WHERE done = 1")
    abstract suspend fun deleteAllDone(): Int
}
