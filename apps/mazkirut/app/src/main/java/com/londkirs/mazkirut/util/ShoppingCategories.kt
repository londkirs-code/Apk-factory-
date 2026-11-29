package com.londkirs.mazkirut.util

/** A supermarket section. The order of [ShoppingCategories.all] is the order shown in the list. */
data class ShoppingCategory(
    val id: String,
    val emoji: String,
    val name: String,
    /** Word beginnings: "עגבני" matches "עגבניות". */
    val prefixes: List<String>,
    /** Short words that must match exactly (or with a plural ending), so "דג" does not catch "דגני". */
    val words: List<String> = emptyList(),
) {
    val title: String get() = "$emoji $name"
}

/** Sorts shopping items into supermarket sections by Hebrew keywords. Pure Kotlin, unit-tested. */
object ShoppingCategories {
    val all = listOf(
        ShoppingCategory(
            "produce", "🥬", "ירקות ופירות",
            listOf(
                "עגבני", "מלפפו", "בצל", "תפוח", "בננ", "תפוז", "לימו", "אבוקדו", "גזר", "חסה", "פלפל",
                "קישוא", "חציל", "תות", "ענב", "אבטיח", "מלון", "אגס", "שזיף", "פטרוזיל", "כוסבר", "שמיר",
                "נענע", "בטט", "כרוב", "ברוקולי", "פטרי", "תירס", "אפרסק", "מנגו", "קיווי", "ירקות", "פירות",
                "דלעת", "סלק", "צנון", "רימו", "תמר", "אננס", "שסק", "ג'ינג'ר", "ג׳ינג׳ר",
            ),
            listOf("שום", "ירק", "פרי"),
        ),
        ShoppingCategory(
            "dairy", "🥛", "חלב וביצים",
            listOf(
                "חלב", "גבינ", "יוגורט", "ביצ", "חמאה", "שמנת", "קוטג", "מעדנ", "פודינג", "בולגרי",
                "מוצרל", "פרמז", "צפתי", "לאבנ", "שוקו", "מילקי", "דנונ", "אשל", "יופלה",
            ),
            listOf("לבן", "גיל"),
        ),
        ShoppingCategory(
            "bakery", "🍞", "לחם ומאפים",
            listOf("לחם", "לחמני", "פית", "חלה", "חלות", "בגט", "טורטי", "עוגה", "עוגו", "עוגי", "קרואס", "מאפ", "בייגל", "קרקר", "פריכי"),
        ),
        ShoppingCategory(
            "meat", "🍗", "בשר ודגים",
            listOf("בשר", "חזה", "שניצל", "כרעיי", "פרגי", "טחו", "קבב", "נקניק", "המבורג", "סלמו", "אמנו", "נתחי", "סטייק", "הודו", "כבד", "שוקיי", "קציצ", "מושט", "בורי", "דניס"),
            listOf("עוף", "עופות", "דג", "דגים"),
        ),
        ShoppingCategory(
            "frozen", "🧊", "קפואים",
            listOf("קפוא", "גלידה", "ארטיק", "בורקס", "פיצה", "קרטיב", "אפונה"),
        ),
        ShoppingCategory(
            "cleaning", "🧼", "ניקיון וטיפוח",
            listOf(
                "סבון", "שמפו", "מרכך", "אקונומיק", "נייר", "מגבו", "טישו", "כביס", "ספוג", "זבל", "מטהר",
                "נוזל", "משחת", "מברשת", "דאודורנט", "תחבוש", "טמפו", "גילוח", "קרם", "כלים", "סקוטש", "אלומיניום", "ניילון",
            ),
        ),
        ShoppingCategory(
            "baby", "👶", "תינוקות",
            listOf("חיתול", "מטרנ", "סימילאק", "מוצץ", "מגבוני תינוק"),
        ),
        ShoppingCategory(
            "drinks", "🧃", "שתייה",
            listOf("סודה", "קולה", "ספרייט", "מיץ", "בירה", "משקה", "פריגת", "תפוזינה", "נביעות", "שוופס"),
            listOf("מים", "יין"),
        ),
        ShoppingCategory(
            "pantry", "🥫", "מזווה",
            listOf(
                "אורז", "פסטה", "ספגטי", "קמח", "סוכר", "מלח", "שמן", "קטשופ", "מיונז", "חומוס", "טחינ",
                "שימור", "טונה", "תבלי", "פפריק", "כמון", "פתיתי", "קוסקוס", "עדשי", "שעועי", "קורנפלקס",
                "דגני", "שיבולת", "גרנולה", "דבש", "ריבה", "ממרח", "שוקולד", "נוטלה", "קפה", "אבקת", "שמרי",
                "אגוז", "שקדי", "בוטנ", "חטיף", "במבה", "ביסלי", "צ'יפס", "צ׳יפס", "פופקורן", "רוטב", "חומץ",
                "סויה", "אטרי", "מרק", "זיתי", "חמוצ",
            ),
            listOf("תה"),
        ),
    )

    val other = ShoppingCategory("other", "🛒", "אחר", emptyList())

    private val pluralEndings = listOf("", "ים", "ות", "ה")

    private fun normalize(word: String): List<String> {
        val clean = word.trim().trim('"', '\'', '״', '׳', ',', '.')
        // "החלב" -> also try "חלב" (Hebrew definite article).
        return if (clean.length > 3 && clean.startsWith("ה")) listOf(clean, clean.substring(1)) else listOf(clean)
    }

    /** How strongly one word points to a category (0 = not at all). */
    private fun wordScore(category: ShoppingCategory, word: String): Int {
        if (category.words.any { exact -> pluralEndings.any { word == exact + it } }) return 10
        return category.prefixes.filter { word.startsWith(it) }.maxOfOrNull { it.length } ?: 0
    }

    /**
     * The section an item belongs to. Each word votes only for the section it matches best
     * ("שוקולד" -> pantry, not dairy's "שוקו"); the section with most votes wins, ties go to the
     * section listed first.
     */
    fun categorize(title: String): ShoppingCategory {
        val totals = IntArray(all.size)
        for (raw in title.split(' ').filter { it.isNotBlank() }) {
            var bestIndex = -1
            var bestScore = 0
            for (form in normalize(raw)) {
                all.forEachIndexed { index, category ->
                    val score = wordScore(category, form)
                    if (score > bestScore) {
                        bestScore = score
                        bestIndex = index
                    }
                }
            }
            if (bestIndex >= 0) totals[bestIndex] += bestScore
        }
        var best = -1
        totals.forEachIndexed { index, total -> if (total > 0 && (best < 0 || total > totals[best])) best = index }
        return if (best < 0) other else all[best]
    }

    /** Position for sorting sections in the list. */
    fun order(category: ShoppingCategory): Int = all.indexOf(category).let { if (it < 0) all.size else it }
}
