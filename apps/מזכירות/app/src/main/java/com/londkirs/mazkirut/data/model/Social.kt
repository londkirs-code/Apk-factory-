package com.londkirs.mazkirut.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Where a connection with a person stands. */
enum class PersonStatus { ACCEPTED, ASKED_ME, I_ASKED;

    companion object {
        fun from(name: String?) = entries.firstOrNull { it.name == name } ?: I_ASKED
    }
}

/** Someone I am connected to (or asked to connect). Mirrors connections/{pairId} in the cloud. */
@Entity(tableName = "people")
data class Person(
    @PrimaryKey val uid: String,
    val name: String,
    val email: String = "",
    /** PersonStatus name. */
    val status: String,
    val since: Long = System.currentTimeMillis(),
    /** How many times something was sent to them; the person picker puts the busiest first. */
    val sentCount: Int = 0,
)

/** "פעילות אחרונה" in ביחד: who added, finished, sent. */
@Entity(tableName = "activity")
data class Activity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val at: Long = System.currentTimeMillis(),
    val peerUid: String? = null,
)

/** A task that went to someone ("העבר") or came from someone. Kept for "ממני · אליי" and the feedback. */
@Entity(tableName = "handoffs")
data class Handoff(
    @PrimaryKey val ref: String,
    val peerUid: String,
    val peerName: String,
    val title: String,
    val outgoing: Boolean,
    val done: Boolean = false,
    val at: Long = System.currentTimeMillis(),
    val doneAt: Long? = null,
)

/** Where a task or list was last sent in a shared list (shared/{sharedId}), to delete it there when it leaves. */
@Entity(tableName = "shared_refs")
data class SharedRef(
    @PrimaryKey val syncId: String,
    /** "task" or "list". */
    val kind: String,
    val sharedId: String,
)
