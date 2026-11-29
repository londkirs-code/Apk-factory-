package com.londkirs.mazkirut.util

/** A one-tap action a task offers: call, message, navigate or open a link. */
enum class ActionKind(val emoji: String, val verb: String) {
    CALL("📞", "חיוג"), WHATSAPP("💬", "וואטסאפ"), SMS("✉️", "הודעה"), NAVIGATE("📍", "ניווט"), WEB("🔗", "קישור")
}

data class TaskAction(val kind: ActionKind, val target: String)

/**
 * Finds the action in a task's words: "להתקשר לאמא" -> call "אמא", "לשלוח וואטסאפ לדני" -> WhatsApp
 * "דני", "לנסוע לדואר" -> navigate "דואר", a URL -> open it. The phrase patterns follow Hamazkir
 * (used with permission). Pure Kotlin, unit-tested.
 */
object TaskActions {
    private val call = Regex("""(?:^|\s)(?:להתקשר|לצלצל|לחייג|להרים\s+טלפון)\s+(?:אל\s+|ל)(.+)""")
    private val message = Regex("""(?:^|\s)(?:לשלוח|לכתוב)\s+(?:(הודעה|וואטסאפ|ווטסאפ|ווצאפ|whatsapp|sms|מסרון|מייל)\s+)?(?:אל\s+|ל)(.+)""", RegexOption.IGNORE_CASE)
    private val navigate = Regex("""(?:^|\s)(?:לנסוע|לנווט|להגיע|לקפוץ)\s+(?:אל\s+|ל)(.+)""")
    private val url = Regex("""https?://\S+|www\.\S+""")
    // Words after the person that are not part of the name ("להתקשר לאמא בקשר לשבת").
    private val stopWords = setOf("בקשר", "לגבי", "כדי", "על", "מחר", "היום", "הערב", "בערב", "בבוקר", "בצהריים", "עכשיו",
        "לקבוע", "לשאול", "לברר", "לבקש", "להזמין", "לבטל", "לאשר", "לספר", "להגיד", "לומר", "ולשאול", "ולברר",
        "ולבקש", "ולקבוע", "אחרי", "לפני", "בשעה", "עם", "את", "של")

    private fun firstWords(rest: String, max: Int = 3): String =
        rest.trim().trimEnd('.', ',', '!', '?').split(Regex("\\s+"))
            .takeWhile { it !in stopWords && !it.first().isDigit() && !it.startsWith("ב-") }
            .take(max).joinToString(" ")

    fun detect(text: String): TaskAction? {
        url.find(text)?.let { return TaskAction(ActionKind.WEB, it.value.let { u -> if (u.startsWith("http")) u else "https://$u" }) }
        call.find(text)?.let { m -> firstWords(m.groupValues[1], 2).takeIf { it.isNotEmpty() }?.let { return TaskAction(ActionKind.CALL, it) } }
        message.find(text)?.let { m ->
            val via = m.groupValues[1].lowercase()
            val who = firstWords(m.groupValues[2], 2).takeIf { it.isNotEmpty() } ?: return null
            val kind = if (via in setOf("הודעה", "sms", "מסרון")) ActionKind.SMS else ActionKind.WHATSAPP
            return TaskAction(kind, who)
        }
        navigate.find(text)?.let { m -> firstWords(m.groupValues[1]).takeIf { it.isNotEmpty() }?.let { return TaskAction(ActionKind.NAVIGATE, it) } }
        return null
    }

    /** Only digits and a leading + (for tel:, sms: and wa.me links). */
    fun cleanNumber(raw: String): String = raw.filter { it.isDigit() || it == '+' }

    /** wa.me wants an international number without + : 050... -> 97250... */
    fun whatsappNumber(raw: String): String {
        val n = cleanNumber(raw).removePrefix("+")
        return if (n.startsWith("0")) "972" + n.drop(1) else n
    }
}
