package com.londkirs.mazkirut.data.local

import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList
import androidx.room.Dao
import androidx.room.Insert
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
}
