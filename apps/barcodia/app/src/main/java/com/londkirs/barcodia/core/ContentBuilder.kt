package com.londkirs.barcodia.core

import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class FieldKind { TEXT, MULTILINE, NUMBER, DECIMAL, PHONE, EMAIL, URL, PASSWORD, CHOICE, SWITCH, DATETIME }

data class FieldSpec(
    val key: String,
    val label: String,
    val kind: FieldKind = FieldKind.TEXT,
    val hint: String = "",
    val required: Boolean = false,
    val options: List<Pair<String, String>> = emptyList(),
    val defaultValue: String = "",
)

/** Ready-made content templates for creating barcodes. */
enum class ContentTemplate(
    val label: String,
    val description: String,
    val matrixOnly: Boolean,
    val fields: List<FieldSpec>,
) {
    TEXT(
        "טקסט", "כל טקסט חופשי, כולל עברית", false,
        listOf(FieldSpec("text", "טקסט", FieldKind.MULTILINE, "מה לכתוב בברקוד?", required = true)),
    ),
    URL(
        "קישור", "כתובת אתר שתיפתח בסריקה", true,
        listOf(FieldSpec("url", "כתובת", FieldKind.URL, "example.com", required = true)),
    ),
    WIFI(
        "רשת Wi‑Fi", "התחברות לרשת בלי להקליד סיסמה", true,
        listOf(
            FieldSpec("ssid", "שם הרשת (SSID)", FieldKind.TEXT, "MyHomeWiFi", required = true),
            FieldSpec(
                "enc", "סוג אבטחה", FieldKind.CHOICE,
                options = listOf("WPA" to "WPA/WPA2/WPA3", "WEP" to "WEP (ישן)", "nopass" to "ללא סיסמה"),
                defaultValue = "WPA",
            ),
            FieldSpec("pass", "סיסמה", FieldKind.PASSWORD, ""),
            FieldSpec("hidden", "רשת מוסתרת", FieldKind.SWITCH, defaultValue = "false"),
        ),
    ),
    CONTACT(
        "איש קשר", "כרטיס ביקור (vCard) שנשמר באנשי הקשר", true,
        listOf(
            FieldSpec("first", "שם פרטי", FieldKind.TEXT, required = true),
            FieldSpec("last", "שם משפחה"),
            FieldSpec("phone", "טלפון", FieldKind.PHONE, "050-0000000"),
            FieldSpec("email", "אימייל", FieldKind.EMAIL, "name@example.com"),
            FieldSpec("org", "חברה / ארגון"),
            FieldSpec("title", "תפקיד"),
            FieldSpec("url", "אתר", FieldKind.URL),
            FieldSpec("address", "כתובת"),
            FieldSpec("note", "הערה", FieldKind.MULTILINE),
        ),
    ),
    EMAIL(
        "אימייל", "פותח הודעת דואר מוכנה לשליחה", true,
        listOf(
            FieldSpec("to", "נמען", FieldKind.EMAIL, "name@example.com", required = true),
            FieldSpec("subject", "נושא"),
            FieldSpec("body", "תוכן ההודעה", FieldKind.MULTILINE),
        ),
    ),
    SMS(
        "הודעת SMS", "פותח הודעה מוכנה לשליחה", true,
        listOf(
            FieldSpec("number", "מספר טלפון", FieldKind.PHONE, required = true),
            FieldSpec("body", "תוכן ההודעה", FieldKind.MULTILINE),
        ),
    ),
    PHONE(
        "טלפון", "חיוג מהיר למספר", true,
        listOf(FieldSpec("number", "מספר טלפון", FieldKind.PHONE, "050-0000000", required = true)),
    ),
    GEO(
        "מיקום", "נקודה במפה לפי קואורדינטות", true,
        listOf(
            FieldSpec("lat", "קו רוחב (Latitude)", FieldKind.DECIMAL, "31.7767", required = true),
            FieldSpec("lon", "קו אורך (Longitude)", FieldKind.DECIMAL, "35.2345", required = true),
            FieldSpec("label", "שם המקום"),
        ),
    ),
    EVENT(
        "אירוע ביומן", "מוסיף אירוע ליומן בסריקה", true,
        listOf(
            FieldSpec("summary", "שם האירוע", FieldKind.TEXT, required = true),
            FieldSpec("start", "התחלה", FieldKind.DATETIME, required = true),
            FieldSpec("end", "סיום", FieldKind.DATETIME),
            FieldSpec("location", "מקום"),
            FieldSpec("description", "תיאור", FieldKind.MULTILINE),
        ),
    ),
    WHATSAPP(
        "וואטסאפ", "פותח שיחת וואטסאפ עם הודעה מוכנה", true,
        listOf(
            FieldSpec("number", "מספר טלפון", FieldKind.PHONE, "050-0000000", required = true),
            FieldSpec("body", "הודעה (רשות)", FieldKind.MULTILINE),
        ),
    ),
    NUMBER(
        "מספר / מוצר", "קוד מוצר, מק״ט או מספר — לברקודים קוויים", false,
        listOf(FieldSpec("value", "ערך", FieldKind.TEXT, required = true)),
    );

    companion object {
        fun defaults(t: ContentTemplate): Map<String, String> {
            val now = System.currentTimeMillis()
            val hour = 3_600_000L
            val start = ((now / hour) + 1) * hour
            return t.fields.associate { f ->
                f.key to when {
                    f.kind == FieldKind.DATETIME && f.key == "start" -> start.toString()
                    f.kind == FieldKind.DATETIME && f.key == "end" -> (start + hour).toString()
                    else -> f.defaultValue
                }
            }
        }
    }
}

data class BuildResult(val content: String?, val error: String? = null)

object ContentBuilder {

    private fun wifiEscape(s: String) = buildString {
        s.forEach { c -> if (c in "\\;,:\"") append('\\'); append(c) }
    }

    private fun vEscape(s: String) = s.replace("\\", "\\\\").replace(",", "\\,").replace(";", "\\;").replace("\n", "\\n")

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    private fun icsDate(ms: Long): String {
        val f = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US)
        f.timeZone = TimeZone.getTimeZone("UTC")
        return f.format(Date(ms))
    }

    fun build(t: ContentTemplate, v: Map<String, String>): BuildResult {
        fun g(k: String) = v[k].orEmpty().trim()
        for (f in t.fields) {
            if (f.required && g(f.key).isEmpty()) return BuildResult(null, "יש למלא: ${f.label}")
        }
        return when (t) {
            ContentTemplate.TEXT -> BuildResult(v["text"].orEmpty().trimEnd())
            ContentTemplate.NUMBER -> BuildResult(g("value"))
            ContentTemplate.URL -> {
                var u = g("url")
                if (u.contains(' ')) return BuildResult(null, "כתובת אתר לא יכולה להכיל רווחים")
                if (!Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(u)) u = "https://$u"
                if (!u.contains('.') && !u.startsWith("http://localhost")) return BuildResult(null, "הכתובת לא נראית תקינה (חסרה סיומת כמו ‎.com‎)")
                BuildResult(u)
            }
            ContentTemplate.WIFI -> {
                val encType = g("enc").ifEmpty { "WPA" }
                val pass = v["pass"].orEmpty()
                if (encType != "nopass" && pass.isEmpty()) return BuildResult(null, "יש להזין סיסמה, או לבחור \"ללא סיסמה\"")
                if (encType == "WPA" && pass.length < 8) return BuildResult(null, "סיסמת WPA צריכה לפחות 8 תווים")
                val sb = StringBuilder("WIFI:T:").append(encType).append(';')
                    .append("S:").append(wifiEscape(v["ssid"].orEmpty())).append(';')
                if (encType != "nopass") sb.append("P:").append(wifiEscape(pass)).append(';')
                if (g("hidden") == "true") sb.append("H:true;")
                sb.append(';')
                BuildResult(sb.toString())
            }
            ContentTemplate.CONTACT -> {
                val first = g("first"); val last = g("last")
                val sb = StringBuilder("BEGIN:VCARD\nVERSION:3.0\n")
                sb.append("N:").append(vEscape(last)).append(';').append(vEscape(first)).append(";;;\n")
                sb.append("FN:").append(vEscape(listOf(first, last).filter { it.isNotEmpty() }.joinToString(" "))).append('\n')
                if (g("org").isNotEmpty()) sb.append("ORG:").append(vEscape(g("org"))).append('\n')
                if (g("title").isNotEmpty()) sb.append("TITLE:").append(vEscape(g("title"))).append('\n')
                if (g("phone").isNotEmpty()) sb.append("TEL;TYPE=CELL:").append(g("phone")).append('\n')
                if (g("email").isNotEmpty()) sb.append("EMAIL:").append(g("email")).append('\n')
                if (g("url").isNotEmpty()) sb.append("URL:").append(g("url")).append('\n')
                if (g("address").isNotEmpty()) sb.append("ADR:;;").append(vEscape(g("address"))).append(";;;;\n")
                if (g("note").isNotEmpty()) sb.append("NOTE:").append(vEscape(g("note"))).append('\n')
                sb.append("END:VCARD")
                BuildResult(sb.toString())
            }
            ContentTemplate.EMAIL -> {
                val to = g("to")
                if (!to.contains('@')) return BuildResult(null, "כתובת האימייל לא תקינה")
                val params = buildList {
                    if (g("subject").isNotEmpty()) add("subject=" + enc(g("subject")))
                    if (v["body"].orEmpty().isNotBlank()) add("body=" + enc(v["body"].orEmpty().trim()))
                }
                BuildResult("mailto:$to" + if (params.isEmpty()) "" else "?" + params.joinToString("&"))
            }
            ContentTemplate.SMS -> {
                val num = g("number").filter { it.isDigit() || it == '+' }
                if (num.length < 3) return BuildResult(null, "מספר הטלפון לא תקין")
                BuildResult("SMSTO:$num:" + v["body"].orEmpty().trim())
            }
            ContentTemplate.PHONE -> {
                val num = g("number").filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
                if (num.length < 3) return BuildResult(null, "מספר הטלפון לא תקין")
                BuildResult("tel:$num")
            }
            ContentTemplate.GEO -> {
                val lat = g("lat").replace(',', '.').toDoubleOrNull()
                val lon = g("lon").replace(',', '.').toDoubleOrNull()
                if (lat == null || lat < -90 || lat > 90) return BuildResult(null, "קו רוחב חייב להיות מספר בין ‎-90‎ ל־90")
                if (lon == null || lon < -180 || lon > 180) return BuildResult(null, "קו אורך חייב להיות מספר בין ‎-180‎ ל־180")
                val label = g("label")
                BuildResult("geo:$lat,$lon" + if (label.isNotEmpty()) "?q=$lat,$lon(${enc(label)})" else "")
            }
            ContentTemplate.WHATSAPP -> {
                var num = g("number").filter { it.isDigit() }
                if (num.length < 7) return BuildResult(null, "מספר הטלפון לא תקין")
                // Local Israeli numbers (05x…) → international format required by WhatsApp links.
                if (num.startsWith("0") && !num.startsWith("00")) num = "972" + num.drop(1)
                if (num.startsWith("00")) num = num.drop(2)
                val body = v["body"].orEmpty().trim()
                BuildResult("https://wa.me/$num" + if (body.isNotEmpty()) "?text=" + enc(body) else "")
            }
            ContentTemplate.EVENT -> {
                val start = g("start").toLongOrNull() ?: return BuildResult(null, "יש לבחור מועד התחלה")
                val end = g("end").toLongOrNull()
                if (end != null && end < start) return BuildResult(null, "מועד הסיום לפני מועד ההתחלה")
                val sb = StringBuilder("BEGIN:VEVENT\n")
                sb.append("SUMMARY:").append(vEscape(g("summary"))).append('\n')
                sb.append("DTSTART:").append(icsDate(start)).append('\n')
                if (end != null) sb.append("DTEND:").append(icsDate(end)).append('\n')
                if (g("location").isNotEmpty()) sb.append("LOCATION:").append(vEscape(g("location"))).append('\n')
                if (g("description").isNotEmpty()) sb.append("DESCRIPTION:").append(vEscape(g("description"))).append('\n')
                sb.append("END:VEVENT")
                BuildResult(sb.toString())
            }
        }
    }
}
