package com.londkirs.mazkirut.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "daily_entries")
data class DailyEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Long,
    val createdAt: Long,
    val title: String,
    val done: Boolean = false,
    @androidx.room.ColumnInfo(defaultValue = "0") val updatedAt: Long = createdAt,
)

@Dao
interface DailyDao {
    @Insert suspend fun insert(entry: DailyEntry)

    @Query("SELECT * FROM daily_entries ORDER BY day DESC, id")
    fun observe(): Flow<List<DailyEntry>>

    @Query("UPDATE daily_entries SET done = :done, updatedAt = MAX(updatedAt + 1, :at) WHERE id = :id AND done != :done")
    suspend fun setDone(id: Long, done: Boolean, at: Long = System.currentTimeMillis())
}
