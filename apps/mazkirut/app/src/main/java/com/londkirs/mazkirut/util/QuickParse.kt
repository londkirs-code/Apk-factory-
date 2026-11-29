package com.londkirs.mazkirut.util

import java.time.LocalDate
import java.time.LocalDateTime

/** What the quick-add line understood from the text. */
data class ParsedTask(val title: String, val dueDate: Long?, val dueTime: Int?)

/** A shopping item and its amount ("2 חלב" -> "חלב", "2"). */
data class ParsedItem(val title: String, val quantity: String)

/**
 * Understands a few simple Hebrew words in the quick-add line, so a task can be created in one go:
 * "להתקשר לנועה מחר 17:30" -> "להתקשר לנועה", tomorrow, 17:30.
 * Anything it does not recognise stays in the title. Pure Kotlin, covered by unit tests.
 */
object QuickParse {
    private val units = listOf(
        "ק\"ג", "ק״ג", "קג", "קילו", "גרם", "ליטר", "יח'", "יח׳", "יחידות", "חבילות", "חבילה",
        "בקבוקים", "בקבוק", "שקיות", "שקית", "קופסאות", "קופסה", "מגשים", "מגש",
    ).joinToString("|") { Regex.escape(it) }
    private const val NUMBER = """\d+(?:[.,]\d+)?"""

    // Hebrew letters are not \w in Java regex, so words are delimited by spaces (the text is padded).
    private val clockTime = Regex("""\s(?:בשעה\s+|ב[-־]?)?([01]?\d|2[0-3]):([0-5]\d)(?=\s)""")
    private val hourOnly = Regex("""\s(?:בשעה\s+|ב[-־])([01]?\d|2[0-3])(?=\s)""")
    private val dayWords = listOf("מחרתיים" to 2L, "מחר" to 1L, "היום" to 0L, "הערב" to 0L)

    fun task(input: String, now: LocalDateTime): ParsedTask {
        var text = " " + input.trim().replace(Regex("\\s+"), " ") + " "
        var days: Long? = null
        var minutes: Int? = null

        clockTime.find(text)?.let { m ->
            minutes = m.groupValues[1].toInt() * 60 + m.groupValues[2].toInt()
            text = text.removeRange(m.range).let { " $it" }
        }
        if (minutes == null) {
            hourOnly.find(text)?.let { m ->
                minutes = m.groupValues[1].toInt() * 60
                text = text.removeRange(m.range).let { " $it" }
            }
        }
        for ((word, offset) in dayWords) {
            val re = Regex("""\s$word(?=\s)""")
            val m = re.find(text) ?: continue
            days = offset
            if (word == "הערב" && minutes == null) minutes = 20 * 60
            text = text.removeRange(m.range).let { " $it" }
            break
        }

        val title = text.trim().replace(Regex("\\s+"), " ")
        if (title.isEmpty()) return ParsedTask(input.trim(), null, null)

        val today = now.toLocalDate()
        val date: LocalDate? = when {
            days != null -> today.plusDays(days!!)
            // A time without a day means the next time that hour comes.
            minutes != null -> if (minutes!! > now.hour * 60 + now.minute) today else today.plusDays(1)
            else -> null
        }
        return ParsedTask(title, date?.toEpochDay(), minutes)
    }

    fun shopping(input: String): ParsedItem {
        val text = input.trim().replace(Regex("\\s+"), " ")
        Regex("""^($NUMBER)\s*($units)?\s+(.+)$""").matchEntire(text)?.let { m ->
            val qty = listOf(m.groupValues[1], m.groupValues[2]).filter { it.isNotEmpty() }.joinToString(" ")
            return ParsedItem(m.groupValues[3].trim(), qty)
        }
        Regex("""^(.+?)\s*[x×*]\s*($NUMBER)$""").matchEntire(text)?.let { m ->
            return ParsedItem(m.groupValues[1].trim(), m.groupValues[2])
        }
        Regex("""^(.+?)\s+($NUMBER)\s*($units)?$""").matchEntire(text)?.let { m ->
            val qty = listOf(m.groupValues[2], m.groupValues[3]).filter { it.isNotEmpty() }.joinToString(" ")
            return ParsedItem(m.groupValues[1].trim(), qty)
        }
        return ParsedItem(text, "")
    }
}
