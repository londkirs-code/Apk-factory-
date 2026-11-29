package com.londkirs.mazkirut.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Sections of the drawer ("מגירה"). Shopping lives in the shopping lists. */
enum class DrawerSection(val label: String, val emoji: String) {
    PEOPLE("אנשים", "🗣️"), DEBT("חובות", "💰"), ORDER("הזמנות", "📦"), IDEA("רעיונות", "💡"), INFO("מידע", "🗂️");

    companion object {
        fun from(name: String?): DrawerSection = entries.firstOrNull { it.name == name } ?: IDEA
    }
}

/**
 * One thing kept for later. PEOPLE: what to tell [person]. DEBT: [amount] > 0 = [person] owes me,
 * < 0 = I owe [person]. ORDER: [person] = where from. [done] = said / paid / arrived.
 */
@Entity(tableName = "drawer", indices = [Index("syncId")])
data class DrawerItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** DrawerSection name. */
    val section: String,
    val text: String,
    val person: String = "",
    val amount: Double? = null,
    val done: Boolean = false,
    val imagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val doneAt: Long? = null,
    /** Sync (see Task.syncId). Added in DB version 10. */
    val syncId: String? = null,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)
