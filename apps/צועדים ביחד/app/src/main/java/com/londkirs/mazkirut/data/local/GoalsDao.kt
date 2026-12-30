package com.londkirs.mazkirut.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.londkirs.mazkirut.data.model.DayBlock
import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.HabitLog
import com.londkirs.mazkirut.data.model.Project
import com.londkirs.mazkirut.data.model.Track
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalsDao {
    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY createdAt")
    fun observeHabits(): Flow<List<Habit>>

    @Query("SELECT * FROM habits WHERE archived = 0")
    suspend fun activeHabits(): List<Habit>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getHabit(id: Long): Habit?

    @Insert
    suspend fun insertHabit(habit: Habit): Long

    @Update
    suspend fun updateHabit(habit: Habit)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: Long)

    @Query("SELECT * FROM habit_logs WHERE day >= :fromDay")
    fun observeLogs(fromDay: Long): Flow<List<HabitLog>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND day >= :fromDay")
    suspend fun logsFor(habitId: Long, fromDay: Long): List<HabitLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putLog(log: HabitLog)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND day = :day")
    suspend fun clearLog(habitId: Long, day: Long)

    @Query("SELECT * FROM tracks WHERE archived = 0 ORDER BY createdAt")
    fun observeTracks(): Flow<List<Track>>

    @Insert
    suspend fun insertTrack(track: Track): Long

    @Update
    suspend fun updateTrack(track: Track)

    @Query("UPDATE habits SET trackId = NULL WHERE trackId = :trackId")
    suspend fun detachHabits(trackId: Long)

    @Query("DELETE FROM tracks WHERE id = :id")
    suspend fun deleteTrack(id: Long)

    @Query("SELECT * FROM day_blocks ORDER BY startMinute")
    fun observeBlocks(): Flow<List<DayBlock>>

    @Insert
    suspend fun insertBlock(block: DayBlock): Long

    @Update
    suspend fun updateBlock(block: DayBlock)

    @Query("DELETE FROM day_blocks WHERE id = :id")
    suspend fun deleteBlock(id: Long)

    @Query("DELETE FROM day_blocks")
    suspend fun clearBlocks()

    @Query("SELECT * FROM projects WHERE status != 'ARCHIVED' ORDER BY createdAt")
    fun observeProjects(): Flow<List<Project>>

    @Insert
    suspend fun insertProject(project: Project): Long

    @Update
    suspend fun updateProject(project: Project)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteProjectRow(id: Long)
}
