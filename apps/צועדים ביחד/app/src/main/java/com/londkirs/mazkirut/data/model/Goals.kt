package com.londkirs.mazkirut.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class HabitFrequency { DAILY, DAYS, RANDOM }

/** A small thing to do regularly. RANDOM = once a day at a surprise time inside a window. */
@Entity(tableName = "habits", indices = [Index("trackId"), Index("syncId")])
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val emoji: String = "",
    /** HabitFrequency name. */
    val frequency: String = HabitFrequency.DAILY.name,
    /** Bit 0 = Sunday ... bit 6 = Saturday (DAYS). */
    val daysMask: Int = 0,
    /** Reminder time (minutes of the day); null = no reminder. Ignored for RANDOM. */
    val timeMinutes: Int? = null,
    val windowStart: Int = 10 * 60,
    val windowEnd: Int = 18 * 60,
    /** AlertType name: NORMAL or FULL_SCREEN. */
    val alertType: String = AlertType.NORMAL.name,
    val trackId: Long? = null,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /** Sync (see Task.syncId). Added in DB version 10. */
    val syncId: String? = null,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

/** One day of one habit. status: DONE, or SKIP ("לא היום"). */
@Entity(tableName = "habit_logs", primaryKeys = ["habitId", "day"])
data class HabitLog(
    val habitId: Long,
    val day: Long,
    val status: String,
    val at: Long = System.currentTimeMillis(),
)

/** A goal ("מסלול") with the reason it matters; habits are its small steps. */
@Entity(tableName = "tracks", indices = [Index("syncId")])
data class Track(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val why: String = "",
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /** Sync (see Task.syncId). Added in DB version 10. */
    val syncId: String? = null,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

enum class BlockKind(val label: String, val emoji: String) {
    WAKE("קימה", "⏰"), PRAYER("תפילה", "🙏"), COMMUTE("דרך", "🚗"), WORK("עבודה", "💼"),
    MEAL("ארוחה", "🍽️"), KIDS("ילדים", "🧒"), SLEEP("שינה", "😴"), OTHER("אחר", "📌");

    companion object {
        fun from(name: String?): BlockKind = entries.firstOrNull { it.name == name } ?: OTHER
    }
}

/** A fixed part of the day ("סדר יום"): work, commute, prayer, sleep... */
@Entity(tableName = "day_blocks", indices = [Index("syncId")])
data class DayBlock(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** BlockKind name. */
    val kind: String = BlockKind.OTHER.name,
    val startMinute: Int,
    val endMinute: Int,
    val daysMask: Int = 0b1111111,
    /** Sync (see Task.syncId). Added in DB version 10. */
    val syncId: String? = null,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

enum class ProjectStatus { ACTIVE, DONE, ARCHIVED }

/** A big goal made of steps (the steps are tasks with projectId set). */
@Entity(tableName = "projects", indices = [Index("syncId")])
data class Project(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** What "done" looks like. */
    val goal: String = "",
    val targetDay: Long? = null,
    /** ProjectStatus name. */
    val status: String = ProjectStatus.ACTIVE.name,
    val createdAt: Long = System.currentTimeMillis(),
    val doneAt: Long? = null,
    /** Sync (see Task.syncId). Added in DB version 10. */
    val syncId: String? = null,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)
