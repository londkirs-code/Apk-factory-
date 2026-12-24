package com.londkirs.mazkirut.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.londkirs.mazkirut.data.model.ListKind
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList
import com.londkirs.mazkirut.util.HebrewCalendar
import java.time.LocalDate

@Entity(tableName = "archive_folders")
data class ArchiveFolder(@PrimaryKey val name: String)

@Entity(tableName = "archive_places")
data class ArchivePlace(@PrimaryKey val listKey: String, val folder: String)

@Dao
abstract class ArchiveDao {
    @Query("SELECT * FROM archive_places") abstract fun places(): Flow<List<ArchivePlace>>
    @Query("SELECT * FROM archive_folders ORDER BY name") abstract fun folders(): Flow<List<ArchiveFolder>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) abstract suspend fun add(folder: ArchiveFolder)
    @Insert(onConflict = OnConflictStrategy.REPLACE) abstract suspend fun put(place: ArchivePlace)
    @Query("DELETE FROM archive_places WHERE listKey = :key") abstract suspend fun restore(key: String)
    @Query("SELECT * FROM archive_places WHERE listKey = :key") abstract suspend fun placement(key: String): ArchivePlace?

    @Transaction
    open suspend fun organize(proposals: Map<String, String>) {
        for ((key, folder) in proposals) {
            if (!placement(key)?.folder.isNullOrEmpty()) continue
            add(ArchiveFolder(folder))
            put(ArchivePlace(key, folder))
        }
    }
}

data class ChecklistItem(val id: Long, val title: String, val done: Boolean)
data class SavedChecklist(val key: String, val title: String, val items: List<ChecklistItem>,
    val shopping: Boolean = false, val firstEntry: Long? = null,
    val createdAt: Long = firstEntry ?: 0L, val updatedAt: Long = createdAt) {
    fun expired(now: Long) = firstEntry != null && now - firstEntry >= 7L * 24 * 3600 * 1000
}

fun dailyTitle(day: Long): String = HebrewCalendar.format(HebrewCalendar.fromGregorian(LocalDate.ofEpochDay(day)))

fun checklistCatalog(lists: List<TaskList>, tasks: List<Task>, daily: List<DailyEntry>): List<SavedChecklist> {
    val groups = tasks.groupBy { it.listId }
    fun rows(items: List<Task>) = items.sortedBy { it.id }.map {
        ChecklistItem(it.id, listOf(it.quantity, it.title).filter(String::isNotBlank).joinToString(" "), it.done)
    }
    return buildList {
        val inbox = groups[null].orEmpty()
        add(SavedChecklist("inbox", "המשימות שלי", rows(inbox),
            createdAt = inbox.minOfOrNull { it.createdAt } ?: 0L,
            updatedAt = inbox.maxOfOrNull { maxOf(it.createdAt, it.updatedAt) } ?: 0L))
        for (list in lists) {
            val entries = groups[list.id].orEmpty()
            val last = entries.maxOfOrNull { maxOf(it.createdAt, it.updatedAt) } ?: 0L
            add(SavedChecklist("list/${list.id}", list.name, rows(entries), list.listKind == ListKind.SHOPPING,
                createdAt = list.createdAt, updatedAt = maxOf(last, list.createdAt, list.updatedAt)))
        }
        for ((day, entries) in daily.groupBy { it.day }) add(SavedChecklist("day/$day", dailyTitle(day),
            entries.map { ChecklistItem(it.id, it.title, it.done) }, firstEntry = entries.minOf { it.createdAt },
            updatedAt = entries.maxOf { maxOf(it.createdAt, it.updatedAt) }))
    }
}

/** Use the same words people already use in folder names, before suggesting new folders. */
fun suggestFolders(all: List<SavedChecklist>, assigned: Map<String, String>, folders: List<String>): Map<String, String> {
    val ignored = setOf("רשימת","רשימה","משימות","רשימות","היום","שלי","עבור","צריך","לעשות","יום","של")
    fun words(text: String) = Regex("[\\p{L}]{2,}").findAll(text.lowercase()).map { it.value }.filter { it !in ignored }.toSet()
    val labels = mapOf(
        "קניות" to setOf("קניות","סופר","מצרכים","חלב","לחם","ירקות"),
        "עבודה" to setOf("עבודה","לקוח","לקוחות","פגישה","ישיבה","משרד","פרויקט"),
        "לימודים" to setOf("לימוד","לימודים","שיעור","מבחן","קורס","מסכת","ללמוד"),
        "בית" to setOf("בית","לבית","תיקונים","ניקיון","דירה","משפחה"),
        "נסיעות" to setOf("טיול","נסיעה","נסיעות","חופשה","טיסה","מלון"))
    val titles = all.associate { it.key to if (it.firstEntry == null) words(it.title) else emptySet() }
    val bodies = all.associate { list -> list.key to words(list.items.joinToString(" ") { it.title }) }
    val counts = titles.values.flatten().groupingBy { it }.eachCount()
    val bodyCounts = bodies.values.flatten().groupingBy { it }.eachCount()
    val byFolder = all.filter { !assigned[it.key].isNullOrBlank() }.groupBy { assigned.getValue(it.key) }
    return buildMap {
        for (list in all.filter { assigned[it.key].isNullOrBlank() }) {
            val title = titles.getValue(list.key)
            val body = bodies.getValue(list.key)
            fun score(tags: Set<String>) = title.intersect(tags).size * 4 + body.intersect(tags).size
            val options = (folders + labels.keys).distinct().associateWith { name ->
                val tags = words(name) + labels[name].orEmpty() + byFolder[name].orEmpty().flatMap { titles.getValue(it.key) }
                score(tags) + if (name == "קניות" && list.shopping) 12 else 0
            }
            val match = options.filterValues { it > 0 }.maxByOrNull { it.value }?.key
            val shared = title.filter { (counts[it] ?: 0) >= 2 }.sortedWith(compareByDescending<String> { counts[it] }.thenBy { it }).firstOrNull()
            val folder = match ?: if (list.firstEntry != null) "רשימות יומיות" else shared ?: body.filter { (bodyCounts[it] ?: 0) >= 2 }.sortedWith(compareByDescending<String> { bodyCounts[it] }.thenBy { it }).firstOrNull()
            if (folder != null) put(list.key, folder)
        }
    }
}
