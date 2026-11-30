package com.londkirs.mazkirut.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.londkirs.mazkirut.data.model.Activity
import com.londkirs.mazkirut.data.model.Handoff
import com.londkirs.mazkirut.data.model.Person
import com.londkirs.mazkirut.data.model.SharedRef
import kotlinx.coroutines.flow.Flow

/** "ביחד": people, activity, handoffs, and where shared rows were last sent. */
@Dao
interface SocialDao {
    @Query("SELECT * FROM people ORDER BY sentCount DESC, name")
    fun observePeople(): Flow<List<Person>>

    @Query("SELECT * FROM people")
    suspend fun people(): List<Person>

    @Query("SELECT * FROM people WHERE uid = :uid")
    suspend fun person(uid: String): Person?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putPerson(p: Person)

    @Query("DELETE FROM people WHERE uid = :uid")
    suspend fun deletePerson(uid: String)

    @Query("DELETE FROM people")
    suspend fun clearPeople()

    @Query("UPDATE people SET sentCount = sentCount + 1 WHERE uid = :uid")
    suspend fun countSent(uid: String)

    @Query("SELECT * FROM activity ORDER BY at DESC LIMIT 30")
    fun observeActivity(): Flow<List<Activity>>

    @Insert
    suspend fun addActivity(a: Activity)

    @Query("DELETE FROM activity WHERE at < :before")
    suspend fun trimActivity(before: Long)

    @Query("SELECT * FROM handoffs ORDER BY at DESC")
    fun observeHandoffs(): Flow<List<Handoff>>

    @Query("SELECT * FROM handoffs WHERE ref = :ref")
    suspend fun handoff(ref: String): Handoff?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putHandoff(h: Handoff)

    @Query("SELECT * FROM shared_refs WHERE syncId = :syncId")
    suspend fun sharedRef(syncId: String): SharedRef?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSharedRef(r: SharedRef)

    @Query("DELETE FROM shared_refs WHERE syncId = :syncId")
    suspend fun deleteSharedRef(syncId: String)
}
