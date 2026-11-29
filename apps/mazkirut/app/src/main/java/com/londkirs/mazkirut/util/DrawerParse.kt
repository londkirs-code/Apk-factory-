package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.DrawerSection

/** What the drawer's add line understood. */
data class ParsedDrawer(val section: DrawerSection, val text: String, val person: String = "", val amount: Double? = null)

/**
 * Sorts a line into the right drawer section: "משה חייב לי 50", "אני חייב לדני מאה",
 * "להגיד למשה על החתונה", "הזמנתי נעליים מאלי אקספרס". Otherwise it stays in [fallback].
 * Hebrew number words are understood ("חמישים", "מאה ועשרים"). Pure Kotlin, unit-tested.
 */
object DrawerParse {
    private val units = mapOf(
        "אחד" to 1, "אחת" to 1, "שניים" to 2, "שתיים" to 2, "שני" to 2, "שתי" to 2, "שלוש" to 3, "שלושה" to 3,
        "ארבע" to 4, "ארבעה" to 4, "חמש" to 5, "חמישה" to 5, "שש" to 6, "שישה" to 6, "שבע" to 7, "שבעה" to 7,
        "שמונה" to 8, "תשע" to 9, "תשעה" to 9, "עשר" to 10, "עשרה" to 10,
        "עשרים" to 20, "שלושים" to 30, "ארבעים" to 40, "חמישים" to 50, "שישים" to 60, "שבעים" to 70,
        "שמונים" to 80, "תשעים" to 90, "מאה" to 100, "מאתיים" to 200, "אלף" to 1000, "אלפיים" to 2000,
    )
    private val shekel = setOf("שקל", "שקלים", "ש\"ח", "ש״ח", "₪", "שח")

    /** "חמישים" -> 50, "מאה ועשרים" -> 120, "120" -> 120, "3 אלף" -> 3000. */
    fun number(words: List<String>): Pair<Double, Int>? {
        var total = 0.0
        var used = 0
        var current = 0.0
        for (raw in words) {
            val w = raw.trim(',', '.').removePrefix("ו")
            val digits = raw.trim(',', '.').removePrefix("₪").replace(",", "").toDoubleOrNull()
            when {
                digits != null && used == 0 -> { current = digits; used++ }
                w == "אלף" && used > 0 -> { current = (if (current == 0.0) 1.0 else current) * 1000; used++ }
                w == "מאות" && used > 0 -> { current *= 100; used++ }
                units[w] != null && (used == 0 || raw.startsWith("ו")) -> { current += units.getValue(w); used++ }
                raw.trim(',', '.') in shekel && used > 0 -> { used++; break }
                else -> break
            }
        }
        total += current
        return if (used > 0) total to used else null
    }

    private fun stripLamed(w: String) = if (w.length > 2 && w.startsWith("ל")) w.substring(1) else w

    fun parse(line: String, fallback: DrawerSection): ParsedDrawer {
        val text = line.trim().replace(Regex("\\s+"), " ")
        val words = text.split(" ")
        // "<name> חייב לי <amount>"
        val owesMe = words.indexOf("חייב").takeIf { it > 0 && words.getOrNull(it + 1) == "לי" }
            ?: words.indexOf("חייבת").takeIf { it > 0 && words.getOrNull(it + 1) == "לי" }
        if (owesMe != null) {
            val who = words.subList(0, owesMe).joinToString(" ")
            val (amount, n) = number(words.drop(owesMe + 2)) ?: (null to 0)
            val about = words.drop(owesMe + 2 + n).joinToString(" ").removePrefix("על ").trim()
            return ParsedDrawer(DrawerSection.DEBT, about, who, amount)
        }
        // "אני חייב ל<name> <amount>"
        if (words.size >= 3 && words[0] == "אני" && (words[1] == "חייב" || words[1] == "חייבת")) {
            val who = stripLamed(words[2])
            val (amount, n) = number(words.drop(3)) ?: (null to 0)
            val about = words.drop(3 + n).joinToString(" ").removePrefix("על ").trim()
            return ParsedDrawer(DrawerSection.DEBT, about, who, amount?.let { -it })
        }
        // "להגיד ל<name> ...", "לספר ל<name> ...", "להזכיר ל<name> ..."
        if (words.size >= 2 && words[0] in setOf("להגיד", "לספר", "להזכיר", "לשאול") && words[1].startsWith("ל")) {
            return ParsedDrawer(DrawerSection.PEOPLE, text, stripLamed(words[1]))
        }
        // "הזמנתי <what> מ<where>"
        if (words.firstOrNull() in setOf("הזמנתי", "הזמנו", "הזמנה")) {
            val fromAt = words.indexOfLast { it.length > 2 && it.startsWith("מ") && words.indexOf(it) > 1 }
            val what = (if (fromAt > 1) words.subList(1, fromAt) else words.drop(1)).joinToString(" ")
            val where = if (fromAt > 1) words.drop(fromAt).joinToString(" ").removePrefix("מ") else ""
            return ParsedDrawer(DrawerSection.ORDER, what.ifEmpty { text }, where)
        }
        if (words.firstOrNull() in setOf("רעיון:", "רעיון")) return ParsedDrawer(DrawerSection.IDEA, words.drop(1).joinToString(" ").ifEmpty { text })
        return ParsedDrawer(fallback, text)
    }
}
