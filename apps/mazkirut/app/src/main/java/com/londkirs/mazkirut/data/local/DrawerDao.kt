package com.londkirs.mazkirut.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.londkirs.mazkirut.data.model.DrawerItem
import kotlinx.coroutines.flow.Flow

@Dao
interface DrawerDao {
    @Query("SELECT * FROM drawer ORDER BY createdAt DESC")
    fun observe(): Flow<List<DrawerItem>>

    @Query("SELECT * FROM drawer WHERE done = 0 AND (section = 'PEOPLE' OR section = 'DEBT')")
    suspend fun openAboutPeople(): List<DrawerItem>

    @Insert
    suspend fun insert(item: DrawerItem): Long

    @Update
    suspend fun update(item: DrawerItem)

    @Query("DELETE FROM drawer WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM drawer WHERE done = 1 AND section = :section")
    suspend fun clearDone(section: String)
}
