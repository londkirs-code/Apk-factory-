package com.londkirs.mazkirut.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** How loud a reminder is. Stored by name in the database. */
enum class AlertType { GENTLE, NORMAL, FULL_SCREEN, ALARM;

    companion object {
        fun from(name: String?): AlertType = entries.firstOrNull { it.name == name } ?: NORMAL
    }
}

/** 0 = regular, 1 = important, 2 = urgent. */
object Priority {
    const val REGULAR = 0
    const val IMPORTANT = 1
    const val URGENT = 2
}

@Entity(tableName = "tasks", indices = [Index("listId")])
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
)

@Entity(tableName = "lists")
data class TaskList(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)
