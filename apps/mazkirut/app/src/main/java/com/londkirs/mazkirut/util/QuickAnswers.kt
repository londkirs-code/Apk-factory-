package com.londkirs.mazkirut.util

/** What the coach knows right now, for answers without the network. */
data class Snapshot(
    val today: List<String> = emptyList(),
    val next: String? = null,
    val shopping: List<String> = emptyList(),
    /** (person, amount): > 0 they owe me, < 0 I owe them. */
    val debts: List<Pair<String, Double>> = emptyList(),
    val info: List<String> = emptyList(),
    val habits: List<String> = emptyList(),
    val projects: List<String> = emptyList(),
    val shabbat: String? = null,
)

/** Instant answers to the common questions, with no Gemini. Pure Kotlin, unit-tested. */
object QuickAnswers {
    const val MENU = "אני עונה מיד על: מה יש לי היום · מה הבא · מה צריך לקנות · מי חייב לי · מה הקוד של… · מתי שבת · מה ההרגלים שלי · מה הפרויקטים שלי."

    private fun has(q: String, vararg any: String) = any.any { q.contains(it) }

    private fun list(items: List<String>, empty: String, head: String) =
        if (items.isEmpty()) empty else head + "\n" + items.take(12).joinToString("\n") { "• $it" } + if (items.size > 12) "\nועוד ${items.size - 12}" else ""

    private fun money(v: Double) = if (v % 1.0 == 0.0) v.toLong().toString() else "%.2f".format(v)

    fun answer(question: String, s: Snapshot): String? {
        val q = question.trim().replace(Regex("\\s+"), " ").trimEnd('?', '!', '.')
        return when {
            has(q, "מה יש לי היום", "מה היום", "מה על הלוח", "מה יש היום") ->
                list(s.today, "אין משימות להיום. יום פנוי 🌿", "היום:")
            has(q, "מה הבא", "מה עכשיו", "מה הדבר הבא") ->
                s.next?.let { "הבא בתור: $it" } ?: "אין משהו קרוב. אפשר לנוח, או לבחור משהו קטן"
            has(q, "לקנות", "קניות", "רשימת קניות") ->
                list(s.shopping, "רשימת הקניות ריקה", "צריך לקנות:")
            has(q, "מי חייב לי", "חובות", "מי חייב", "למי אני חייב") -> {
                if (s.debts.isEmpty()) "אין חובות פתוחים"
                else "חובות:\n" + s.debts.joinToString("\n") { (who, v) -> if (v >= 0) "• $who חייב לך ${money(v)}" else "• אתה חייב ל$who ${money(-v)}" }
            }
            Regex("""מה (ה)?(קוד|מספר|סיסמה|כתובת|מידה)""").containsMatchIn(q) -> {
                val words = q.split(" ").drop(2).map { it.removePrefix("של").removePrefix("ה") }.filter { it.length > 1 }
                val hits = s.info.filter { info -> words.any { w -> info.contains(w) } }
                    .ifEmpty { s.info.filter { info -> q.split(" ").getOrNull(1)?.let { info.contains(it.removePrefix("ה")) } == true } }
                if (hits.isEmpty()) "לא מצאתי את זה במגירה ← מידע" else hits.take(5).joinToString("\n") { "• $it" }
            }
            has(q, "מתי שבת", "כניסת שבת", "הדלקת נרות", "מתי נכנסת שבת") ->
                s.shabbat ?: "צריך לבחור עיר בהגדרות ← זמני היום ושבת"
            has(q, "ההרגלים שלי", "מה ההרגלים", "הרגלים") -> list(s.habits, "עוד אין הרגלים", "ההרגלים שלך:")
            has(q, "הפרויקטים שלי", "מה הפרויקטים", "פרויקטים") -> list(s.projects, "עוד אין פרויקטים פתוחים", "הפרויקטים שלך:")
            else -> null
        }
    }
}
