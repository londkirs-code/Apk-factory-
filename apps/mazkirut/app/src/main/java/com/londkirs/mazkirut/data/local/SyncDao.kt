package com.londkirs.mazkirut.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.londkirs.mazkirut.data.model.DayBlock
import com.londkirs.mazkirut.data.model.DrawerItem
import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.HabitLog
import com.londkirs.mazkirut.data.model.Project
import com.londkirs.mazkirut.data.model.Series
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.Track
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

    @Query("SELECT * FROM series WHERE updatedAt > :since AND syncId IS NOT NULL")
    suspend fun seriesChangedSince(since: Long): List<Series>

    @Query("SELECT * FROM series WHERE syncId = :syncId LIMIT 1")
    suspend fun seriesBySync(syncId: String): Series?

    @Query("SELECT * FROM series WHERE id = :id")
    suspend fun seriesById(id: Long): Series?

    @Insert
    suspend fun insertSeries(row: Series): Long

    @Update
    suspend fun updateSeries(row: Series)

    @Query("DELETE FROM series WHERE syncId = :syncId")
    suspend fun deleteSeriesBySync(syncId: String)

    @Query("SELECT * FROM habits WHERE updatedAt > :since AND syncId IS NOT NULL")
    suspend fun habitsChangedSince(since: Long): List<Habit>

    @Query("SELECT * FROM habits WHERE syncId = :syncId LIMIT 1")
    suspend fun habitsBySync(syncId: String): Habit?

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun habitsById(id: Long): Habit?

    @Insert
    suspend fun insertHabit(row: Habit): Long

    @Update
    suspend fun updateHabit(row: Habit)

    @Query("DELETE FROM habits WHERE syncId = :syncId")
    suspend fun deleteHabitBySync(syncId: String)

    @Query("SELECT * FROM tracks WHERE updatedAt > :since AND syncId IS NOT NULL")
    suspend fun tracksChangedSince(since: Long): List<Track>

    @Query("SELECT * FROM tracks WHERE syncId = :syncId LIMIT 1")
    suspend fun tracksBySync(syncId: String): Track?

    @Query("SELECT * FROM tracks WHERE id = :id")
    suspend fun tracksById(id: Long): Track?

    @Insert
    suspend fun insertTrack(row: Track): Long

    @Update
    suspend fun updateTrack(row: Track)

    @Query("DELETE FROM tracks WHERE syncId = :syncId")
    suspend fun deleteTrackBySync(syncId: String)

    @Query("SELECT * FROM projects WHERE updatedAt > :since AND syncId IS NOT NULL")
    suspend fun projectsChangedSince(since: Long): List<Project>

    @Query("SELECT * FROM projects WHERE syncId = :syncId LIMIT 1")
    suspend fun projectsBySync(syncId: String): Project?

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun projectsById(id: Long): Project?

    @Insert
    suspend fun insertProject(row: Project): Long

    @Update
    suspend fun updateProject(row: Project)

    @Query("DELETE FROM projects WHERE syncId = :syncId")
    suspend fun deleteProjectBySync(syncId: String)

    @Query("SELECT * FROM day_blocks WHERE updatedAt > :since AND syncId IS NOT NULL")
    suspend fun dayblocksChangedSince(since: Long): List<DayBlock>

    @Query("SELECT * FROM day_blocks WHERE syncId = :syncId LIMIT 1")
    suspend fun dayblocksBySync(syncId: String): DayBlock?

    @Query("SELECT * FROM day_blocks WHERE id = :id")
    suspend fun dayblocksById(id: Long): DayBlock?

    @Insert
    suspend fun insertDayBlock(row: DayBlock): Long

    @Update
    suspend fun updateDayBlock(row: DayBlock)

    @Query("DELETE FROM day_blocks WHERE syncId = :syncId")
    suspend fun deleteDayBlockBySync(syncId: String)

    @Query("SELECT * FROM drawer WHERE updatedAt > :since AND syncId IS NOT NULL")
    suspend fun drawerChangedSince(since: Long): List<DrawerItem>

    @Query("SELECT * FROM drawer WHERE syncId = :syncId LIMIT 1")
    suspend fun drawerBySync(syncId: String): DrawerItem?

    @Query("SELECT * FROM drawer WHERE id = :id")
    suspend fun drawerById(id: Long): DrawerItem?

    @Insert
    suspend fun insertDrawerItem(row: DrawerItem): Long

    @Update
    suspend fun updateDrawerItem(row: DrawerItem)

    @Query("DELETE FROM drawer WHERE syncId = :syncId")
    suspend fun deleteDrawerItemBySync(syncId: String)

    // ---- A habit's days: no syncId of their own; "at" is when it was marked ----

    @Query("SELECT * FROM habit_logs WHERE at > :since")
    suspend fun habitLogsChangedSince(since: Long): List<HabitLog>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND day = :day")
    suspend fun habitLog(habitId: Long, day: Long): HabitLog?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putHabitLog(log: HabitLog)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND day = :day")
    suspend fun deleteHabitLog(habitId: Long, day: Long)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId")
    suspend fun deleteHabitLogs(habitId: Long)

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun taskById(id: Long): Task?

    @Query("SELECT * FROM lists WHERE id = :id")
    suspend fun listById(id: Long): TaskList?

    @Query("UPDATE tasks SET projectId = NULL WHERE projectId = :projectId")
    suspend fun detachSteps(projectId: Long)

    @Query("UPDATE habits SET trackId = NULL WHERE trackId = :trackId")
    suspend fun detachHabits(trackId: Long)

    /** A deletion that came from another phone is not sent back (it would undo a later re-creation there). */
    @Query("DELETE FROM sync_tombstones WHERE syncId = :syncId")
    suspend fun forgetTombstone(syncId: String)

    /** Any change to what is synced, to push it soon after. */
    @Query(
        "SELECT MAX(m) FROM (SELECT MAX(updatedAt) AS m FROM tasks UNION ALL SELECT MAX(updatedAt) FROM lists " +
            "UNION ALL SELECT MAX(updatedAt) FROM series UNION ALL SELECT MAX(updatedAt) FROM habits " +
            "UNION ALL SELECT MAX(updatedAt) FROM tracks UNION ALL SELECT MAX(updatedAt) FROM projects " +
            "UNION ALL SELECT MAX(updatedAt) FROM day_blocks UNION ALL SELECT MAX(updatedAt) FROM drawer " +
            "UNION ALL SELECT MAX(at) FROM habit_logs UNION ALL SELECT MAX(at) FROM sync_tombstones)"
    )
    fun observeLastChange(): Flow<Long?>
}
