package com.londkirs.mazkirut.util

import java.time.LocalDate
import java.time.LocalDateTime

/** What the quick-add line understood from the text. */
data class ParsedTask(val title: String, val dueDate: Long?, val dueTime: Int?)

/** A repeating reminder understood from one line: "כל ראשון ורביעי ב־19:30 לקחת כדור". */
data class ParsedRepeat(val title: String, val rule: RepeatRule)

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

    private val dayNames = listOf("ראשון", "שני", "שלישי", "רביעי", "חמישי", "שישי", "שבת")
    private fun dayIndex(word: String?): Int? = word?.trim(',', '.')?.let { w ->
        dayNames.indexOf(w).takeIf { it >= 0 } ?: dayNames.indexOf(w.removePrefix("ו")).takeIf { it >= 0 }
    }

    /**
     * Understands repeating phrases: "כל יום", "כל בוקר/ערב", "כל יומיים", "כל 3 ימים", "כל שבוע",
     * "כל ראשון ורביעי", "כל יום שני", "כל חודש (ב־10 לחודש)", "כל שנה". Returns null when the
     * line does not repeat. The time comes from the usual time words ("ב־8", "19:30").
     */
    fun repeat(input: String, now: LocalDateTime): ParsedRepeat? {
        val tokens = input.trim().split(Regex("\\s+")).toMutableList()
        val i = tokens.indexOfFirst { it == "כל" || it == "בכל" || it == "בימי" }
        if (i < 0) return null
        val today = now.toLocalDate()
        fun tok(k: Int) = tokens.getOrNull(k)?.trim(',', '.')
        var j = i + 1
        var kind: RepeatKind
        var interval = 1
        var mask = 0
        var defaultTime = 8 * 60
        val first = tok(j) ?: return null
        when {
            first == "יום" && dayIndex(tok(j + 1)) == null -> { kind = RepeatKind.DAILY; j++ }
            first == "יומיים" -> { kind = RepeatKind.DAILY; interval = 2; j++ }
            first == "בוקר" -> { kind = RepeatKind.DAILY; j++ }
            first == "צהריים" -> { kind = RepeatKind.DAILY; defaultTime = 13 * 60; j++ }
            first == "ערב" -> { kind = RepeatKind.DAILY; defaultTime = 20 * 60; j++ }
            first == "לילה" -> { kind = RepeatKind.DAILY; defaultTime = 22 * 60; j++ }
            first == "שבוע" -> { kind = RepeatKind.WEEKLY; mask = RepeatRule.bit(today.dayOfWeek); j++ }
            first == "שבועיים" -> { kind = RepeatKind.WEEKLY; interval = 2; mask = RepeatRule.bit(today.dayOfWeek); j++ }
            first == "חודש" -> { kind = RepeatKind.MONTHLY; j++ }
            first == "שנה" -> { kind = RepeatKind.YEARLY; j++ }
            first.toIntOrNull() != null && tok(j + 1) in setOf("ימים", "שבועות", "חודשים") -> {
                interval = first.toInt().coerceIn(1, 365)
                kind = when (tok(j + 1)) {
                    "ימים" -> RepeatKind.DAILY
                    "שבועות" -> RepeatKind.WEEKLY.also { mask = RepeatRule.bit(today.dayOfWeek) }
                    else -> RepeatKind.MONTHLY
                }
                j += 2
            }
            else -> {
                if (first == "יום") j++
                while (true) {
                    val d = dayIndex(tok(j)) ?: break
                    mask = mask or (1 shl d)
                    j++
                    if (tok(j) == "ו") j++
                }
                if (mask == 0) return null
                kind = RepeatKind.WEEKLY
            }
        }
        repeat(j - i) { tokens.removeAt(i) }
        var rest = " " + tokens.joinToString(" ") + " "

        var dayOfMonth = today.dayOfMonth
        Regex("""\s(?:ב[-־]?)?(\d{1,2})\s+לחודש(?=\s)""").find(rest)?.let { m ->
            dayOfMonth = m.groupValues[1].toInt().coerceIn(1, 31)
            if (kind != RepeatKind.MONTHLY) kind = RepeatKind.MONTHLY
            rest = rest.removeRange(m.range).let { " $it" }
        }
        val parsed = task(rest, now)
        val title = parsed.title.trim()
        if (title.isEmpty()) return null
        return ParsedRepeat(
            title,
            RepeatRule(
                kind = kind, interval = interval, daysMask = mask,
                dayOfMonth = dayOfMonth, month = today.monthValue,
                times = listOf(parsed.dueTime ?: defaultTime),
                startDay = today.toEpochDay(),
            ),
        )
    }
}
