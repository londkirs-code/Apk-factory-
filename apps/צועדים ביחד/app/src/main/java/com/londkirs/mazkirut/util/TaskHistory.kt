package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.EventType
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskEvent
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** "מה קרה עם המשימה": a readable line for every logged event. */
object TaskHistory {

    data class Line(val icon: String, val text: String, val at: Long)

    /** Compact description of what the editor changed, e.g. "title,due". Empty = nothing that matters. */
    fun changes(before: Task, after: Task): String = buildList {
        if (before.title != after.title) add("title")
        if (before.dueDate != after.dueDate || before.dueTime != after.dueTime) {
            add("due:" + (after.dueDate?.toString() ?: "") + ":" + (after.dueTime?.toString() ?: ""))
        }
        if (before.priority != after.priority) add("priority")
        if (before.listId != after.listId) add("list")
        if (before.note != after.note) add("note")
        if (before.alertType != after.alertType || before.reminderOn != after.reminderOn) add("alert")
    }.joinToString(",")

    /** All lines, oldest first. Tasks from before 0.14 have no CREATED event, so one is added from [Task.createdAt]. */
    fun lines(task: Task, events: List<TaskEvent>, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): List<Line> {
        val out = mutableListOf<Line>()
        if (events.none { it.type == EventType.CREATED.name }) out += Line("✨", "נוצרה", task.createdAt)
        events.sortedWith(compareBy({ it.at }, { it.id })).forEach { e -> describe(e, today, zone)?.let { out += it } }
        return out
    }

    fun describe(e: TaskEvent, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): Line? {
        val type = EventType.entries.firstOrNull { it.name == e.type } ?: return null
        val (icon, text) = when (type) {
            EventType.CREATED -> "✨" to "נוצרה"
            EventType.REMINDED -> "🔔" to "הגיעה תזכורת"
            EventType.FOLLOW_UP -> "❓" to "נשאלת \"ביצעת כבר?\""
            EventType.SNOOZED -> "⏰" to snoozeText(e.detail, today)
            EventType.DONE -> "✅" to "בוצעה"
            EventType.DISMISSED -> "🚫" to "נסגרה כלא רלוונטית"
            EventType.REOPENED -> "↩️" to "נפתחה מחדש"
            EventType.UNSCHEDULED -> "📥" to "הוסר המועד, מחכה ברשימה"
            EventType.STUCK -> "🧱" to stuckText(e.detail)
            EventType.EDITED -> "✏️" to editText(e.detail, today)
        }
        return Line(icon, text, e.at)
    }

    private fun snoozeText(detail: String, today: LocalDate): String {
        if (detail == "tomorrow") return "נדחתה למחר"
        val target = runCatching { LocalDateTime.parse(detail) }.getOrNull() ?: return "נדחתה"
        return "נדחתה ל" + whenText(target.toLocalDate().toEpochDay(), target.hour * 60 + target.minute, today)
    }

    private fun stuckText(detail: String) = when (detail) {
        "big" -> "\"גדול עליי\": פורקה לצעד קטן"
        "unclear" -> "\"לא ברור לי מה לעשות\""
        "no_time" -> "\"אין לי זמן עכשיו\""
        "not_important" -> "\"זה לא חשוב לי\""
        else -> "נתקעה"
    }

    private fun editText(detail: String, today: LocalDate): String {
        val parts = detail.split(',').filter { it.isNotBlank() }
        val due = parts.firstOrNull { it.startsWith("due:") }
        val names = parts.filterNot { it.startsWith("due:") }.mapNotNull {
            when (it) {
                "title" -> "הכותרת"
                "priority" -> "החשיבות"
                "list" -> "הרשימה"
                "note" -> "ההערה"
                "alert" -> "התזכורת"
                else -> null
            }
        }
        val dueText = due?.let {
            val f = it.removePrefix("due:").split(':')
            val day = f.getOrNull(0)?.toLongOrNull()
            val minute = f.getOrNull(1)?.toIntOrNull()
            if (day == null) "הוסר המועד" else "המועד שונה ל" + whenText(day, minute, today)
        }
        return when {
            dueText != null && names.isEmpty() -> dueText
            dueText != null -> "$dueText, ושונו גם " + names.joinToString(", ")
            names.isNotEmpty() -> "שונו " + names.joinToString(", ")
            else -> "נערכה"
        }
    }

    private fun whenText(epochDay: Long, minute: Int?, today: LocalDate): String {
        val day = Format.date(epochDay, today)
        return if (minute == null) day else "$day ב-${Format.time(minute)}"
    }

    /** "היום 14:05", "אתמול 09:00", or a date. */
    fun stamp(at: Long, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): String {
        val t = Instant.ofEpochMilli(at).atZone(zone).toLocalDateTime()
        return Format.date(t.toLocalDate().toEpochDay(), today) + " " + Format.time(t.hour * 60 + t.minute)
    }
}
