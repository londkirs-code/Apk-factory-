package com.londkirs.mazkirut.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList
import com.londkirs.mazkirut.data.model.Tombstone
import kotlinx.coroutines.flow.Flow

/** What the sync reads and writes. Local changes are found by updatedAt (kept by triggers, see AppDatabase). */
@Dao
interface SyncDao {
    @Query("SELECT * FROM tasks WHERE updatedAt > :since AND syncId IS NOT NULL")
    suspend fun tasksChangedSince(since: Long): List<Task>

    @Query("SELECT * FROM lists WHERE updatedAt > :since AND syncId IS NOT NULL")
    suspend fun listsChangedSince(since: Long): List<TaskList>

    @Query("SELECT * FROM sync_tombstones WHERE at > :since")
    suspend fun tombstonesSince(since: Long): List<Tombstone>

    @Query("SELECT * FROM tasks WHERE syncId = :syncId LIMIT 1")
    suspend fun taskBySync(syncId: String): Task?

    @Query("SELECT * FROM lists WHERE syncId = :syncId LIMIT 1")
    suspend fun listBySync(syncId: String): TaskList?

    @Query("SELECT * FROM lists")
    suspend fun allLists(): List<TaskList>

    @Insert
    suspend fun insertTask(task: Task): Long

    @Update
    suspend fun updateTask(task: Task)

    @Insert
    suspend fun insertList(list: TaskList): Long

    @Update
    suspend fun updateList(list: TaskList)

    @Query("DELETE FROM tasks WHERE syncId = :syncId")
    suspend fun deleteTaskBySync(syncId: String)

    @Query("UPDATE tasks SET listId = NULL WHERE listId = :listId")
    suspend fun detachTasks(listId: Long)

    @Query("DELETE FROM lists WHERE syncId = :syncId")
    suspend fun deleteListBySync(syncId: String)

    /** Any change to what is synced, to push it soon after. */
    @Query("SELECT MAX(m) FROM (SELECT MAX(updatedAt) AS m FROM tasks UNION ALL SELECT MAX(updatedAt) FROM lists UNION ALL SELECT MAX(at) FROM sync_tombstones)")
    fun observeLastChange(): Flow<Long?>
}
