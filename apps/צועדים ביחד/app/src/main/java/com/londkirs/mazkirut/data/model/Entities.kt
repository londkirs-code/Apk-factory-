package com.londkirs.mazkirut.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** How loud a reminder is. Stored by name in the database. AUTO = decided by importance and intensity. */
enum class AlertType { AUTO, GENTLE, NORMAL, FULL_SCREEN, ALARM;

    companion object {
        fun from(name: String?): AlertType = entries.firstOrNull { it.name == name } ?: NORMAL
    }
}

/** LIST = a regular list / checklist. SHOPPING = a shopping list (sections, quantities, cart). */
enum class ListKind { LIST, SHOPPING;

    companion object {
        fun from(name: String?): ListKind = entries.firstOrNull { it.name == name } ?: LIST
    }
}

/** -1 = low, 0 = regular, 1 = important, 2 = urgent. */
object Priority {
    const val LOW = -1
    const val REGULAR = 0
    const val IMPORTANT = 1
    const val URGENT = 2
}

@Entity(tableName = "tasks", indices = [Index("listId"), Index("syncId")])
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    val listId: Long? = null,
    val priority: Int = Priority.REGULAR,
    /** Local date as epoch day, or null when the task has no date. */
    val dueDate: Long? = null,
    /** Minutes after local midnight, or null when the task has no time. */
    val dueTime: Int? = null,
    val reminderOn: Boolean = false,
    val remindBeforeMin: Int = 0,
    /** Absolute time (epoch millis) at which the reminder fires; null = no reminder. */
    val remindAt: Long? = null,
    val alertType: String = AlertType.NORMAL.name,
    val done: Boolean = false,
    val doneAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    /** Shopping lists: free-text amount, e.g. "2" or "1 ק״ג". Empty = none. Added in DB version 2. */
    @ColumnInfo(defaultValue = "") val quantity: String = "",
    /** How many times the reminder was put off. Added in DB version 3. */
    @ColumnInfo(defaultValue = "0") val snoozeCount: Int = 0,
    /** The repeating reminder this occurrence belongs to, if any. Added in DB version 3. */
    val seriesId: Long? = null,
    /** Closed as "לא רלוונטי" (done = true as well). Added in DB version 3. */
    @ColumnInfo(defaultValue = "0") val dismissed: Boolean = false,
    /** Emoji shown before the title; empty = automatic. Added in DB version 3. */
    @ColumnInfo(defaultValue = "") val emoji: String = "",
    /** Photo attached to the task (app-private file). Added in DB version 3. */
    val imagePath: String? = null,
    /** Phone number (or other target) remembered for the one-tap action. Added in DB version 5. */
    val actionTarget: String? = null,
    /** A step of this project, if any. Added in DB version 6. */
    val projectId: Long? = null,
    /** Order of the step inside its project. Added in DB version 6. */
    val stepOrder: Int? = null,
    /** Same task on every device (sync). Filled by a database trigger. Added in DB version 9. */
    val syncId: String? = null,
    /** Last change (epoch millis), kept by a database trigger. Added in DB version 9. */
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
    /** Sent to me by someone ("העבר" / "הקפץ"): their uid and name. Added in DB version 11. */
    val fromUid: String? = null,
    @ColumnInfo(defaultValue = "") val fromName: String = "",
    /** In a shared list: who added it and who finished it (null = me). Added in DB version 11. */
    val addedBy: String? = null,
    @ColumnInfo(defaultValue = "") val addedByName: String = "",
    val doneBy: String? = null,
    @ColumnInfo(defaultValue = "") val doneByName: String = "",
)

@Entity(tableName = "lists", indices = [Index("syncId")])
data class TaskList(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    /** ListKind name. Added in DB version 2. */
    @ColumnInfo(defaultValue = "LIST") val kind: String = ListKind.LIST.name,
    /** Sync, as in [Task]. Added in DB version 9. */
    val syncId: String? = null,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
    /** Shared with people (shared/{syncId} in the cloud). Added in DB version 11. */
    @ColumnInfo(defaultValue = "0") val shared: Boolean = false,
    /** Who shares it, "uid=name" separated by newlines (see util/Members). */
    @ColumnInfo(defaultValue = "") val members: String = "",
    /** uid of who made it shared. */
    val owner: String? = null,
) {
    val listKind: ListKind get() = ListKind.from(kind)
}

/** What was bought before, so the shopping list can suggest it again with one tap. */
@Entity(tableName = "shopping_history")
data class ShoppingHistory(
    @PrimaryKey val name: String,
    val count: Int,
    val lastAt: Long,
)

/** A repeating reminder. Each upcoming occurrence is a [Task] with [Task.seriesId] = id. */
@Entity(tableName = "series", indices = [Index("syncId")])
data class Series(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    val listId: Long? = null,
    val priority: Int = Priority.REGULAR,
    val alertType: String = AlertType.AUTO.name,
    /** RepeatKind name. */
    val kind: String,
    val interval: Int = 1,
    val daysMask: Int = 0,
    val dayOfMonth: Int = 1,
    val month: Int = 1,
    val hebrewMonth: Int = 7,
    val hebrewDay: Int = 1,
    /** Minutes of the day, comma separated: "480,1200". */
    val times: String = "480",
    val startDay: Long,
    val endDay: Long? = null,
    val skipShabbat: Boolean = false,
    /** Paused until this moment (epoch millis); Long.MAX_VALUE = until resumed. */
    val pausedUntil: Long? = null,
    /** Stopped for good: no more occurrences. */
    val stopped: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /** Sync (see Task.syncId). Added in DB version 10. */
    val syncId: String? = null,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

/** What happened to a task and when (for "התקדמות" statistics). */
@Entity(tableName = "task_events", indices = [Index("taskId")])
data class TaskEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    /** EventType name. */
    val type: String,
    val at: Long = System.currentTimeMillis(),
    val detail: String = "",
)

/** Stored by name. New types are only appended, so old rows stay readable. */
enum class EventType { REMINDED, SNOOZED, DONE, DISMISSED, STUCK, FOLLOW_UP, CREATED, EDITED, REOPENED, UNSCHEDULED }

/** A task or list deleted on this device, waiting to be deleted on the others. Written by a trigger. */
@Entity(tableName = "sync_tombstones")
data class Tombstone(
    @PrimaryKey val syncId: String,
    /** "task" or "list". */
    val kind: String,
    val at: Long,
)
