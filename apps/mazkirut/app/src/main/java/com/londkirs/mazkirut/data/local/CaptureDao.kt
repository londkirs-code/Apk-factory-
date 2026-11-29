package com.londkirs.mazkirut.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.londkirs.mazkirut.data.model.Draft
import com.londkirs.mazkirut.data.model.Miss
import kotlinx.coroutines.flow.Flow

@Dao
interface CaptureDao {
    @Query("SELECT * FROM drafts ORDER BY createdAt")
    fun observeDrafts(): Flow<List<Draft>>

    @Insert
    suspend fun insertDraft(draft: Draft): Long

    @Update
    suspend fun updateDraft(draft: Draft)

    @Query("DELETE FROM drafts WHERE id = :id")
    suspend fun deleteDraft(id: Long)

    @Query("SELECT * FROM misses ORDER BY createdAt DESC LIMIT 200")
    fun observeMisses(): Flow<List<Miss>>

    @Insert
    suspend fun insertMiss(miss: Miss): Long

    @Query("DELETE FROM misses WHERE id = :id")
    suspend fun deleteMiss(id: Long)
}
