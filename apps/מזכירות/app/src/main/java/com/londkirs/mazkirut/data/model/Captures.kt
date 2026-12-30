package com.londkirs.mazkirut.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.londkirs.mazkirut.util.ItemType
import com.londkirs.mazkirut.util.UnpackItem

/** An item from "לפרוק" that waits in "לבדיקה" until the user approves, fixes or drops it. */
@Entity(tableName = "drafts")
data class Draft(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** ItemType name. */
    val type: String,
    val title: String,
    val details: String = "",
    val dueDate: Long? = null,
    val dueTime: Int? = null,
    val importance: Int = 3,
    val confidence: Double = 0.5,
    val question: String? = null,
    val person: String = "",
    val amount: Double? = null,
    /** DrawerSection name, or null = by type. */
    val drawer: String? = null,
    /** Minutes of the day, comma separated. */
    val repeatTimes: String = "",
    val repeatDays: Int = 0,
    val repeatUntil: Long? = null,
    /** ItemType name the model was also considering. */
    val altType: String? = null,
    /** What was said or written, for "הבין לא נכון". */
    val source: String = "",
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun toItem() = UnpackItem(
        type = ItemType.from(type) ?: ItemType.NOTE, title = title, details = details, dueDate = dueDate, dueTime = dueTime,
        importance = importance, confidence = confidence, question = question, person = person, amount = amount,
        drawer = drawer?.let { DrawerSection.from(it) },
        repeatTimes = repeatTimes.split(',').mapNotNull { it.trim().toIntOrNull() }, repeatDays = repeatDays, repeatUntil = repeatUntil,
        altType = ItemType.from(altType),
    )

    companion object {
        fun of(item: UnpackItem, source: String) = Draft(
            type = item.type.name, title = item.title, details = item.details, dueDate = item.dueDate, dueTime = item.dueTime,
            importance = item.importance, confidence = item.confidence, question = item.question, person = item.person, amount = item.amount,
            drawer = item.drawer?.name, repeatTimes = item.repeatTimes.joinToString(","), repeatDays = item.repeatDays,
            repeatUntil = item.repeatUntil, altType = item.altType?.name, source = source,
        )
    }
}

/** "שמע לא נכון" / "הבין לא נכון": kept so mistakes can be seen, and words learned. */
@Entity(tableName = "misses")
data class Miss(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** HEARD = the words were wrong; UNDERSTOOD = the words were right, the meaning was wrong. */
    val kind: String,
    val got: String,
    val meant: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)
