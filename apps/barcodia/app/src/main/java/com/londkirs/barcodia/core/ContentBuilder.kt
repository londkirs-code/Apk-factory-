package com.londkirs.barcodia.core

import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class FieldKind { TEXT, MULTILINE, NUMBER, DECIMAL, PHONE, EMAIL, URL, PASSWORD, CHOICE, SWITCH, DATETIME, IMAGE }

data class FieldSpec(
    val key: String,
    val label: String,
    val kind: FieldKind = FieldKind.TEXT,
    val hint: String = "",
    val required: Boolean = false,
    val options: List<Pair<String, String>> = emptyList(),
    val defaultValue: String = "",
)

/**
 * Ready-made content templates for creating barcodes, ordered from the most common to the least.
 * [common] templates are shown first under "נפוצים".
 */
enum class ContentTemplate(
    val label: String,
    val description: String,
    val matrixOnly: Boolean,
    val fields: List<FieldSpec>,
    val common: Boolean = true,
) {
    URL(
        "קישור", "כתובת אתר שתיפתח בסריקה", true,
        listOf(FieldSpec("url", "כתובת", FieldKind.URL, "example.com", required = true)),
    ),
    TEXT(
        "טקסט", "כל טקסט חופשי, כולל עברית", false,
        listOf(FieldSpec("text", "טקסט", FieldKind.MULTILINE, "מה לכתוב בברקוד?", required = true)),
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
    WHATSAPP(
        "וואטסאפ", "פותח שיחת וואטסאפ עם הודעה מוכנה", true,
        listOf(
            FieldSpec("number", "מספר טלפון", FieldKind.PHONE, "050-0000000", required = true),
            FieldSpec("body", "הודעה (רשות)", FieldKind.MULTILINE),
        ),
    ),
    PHONE(
        "טלפון", "חיוג מהיר למספר", true,
        listOf(FieldSpec("number", "מספר טלפון", FieldKind.PHONE, "050-0000000", required = true)),
    ),
    SMS(
        "הודעת SMS", "פותח הודעה מוכנה לשליחה", true,
        listOf(
            FieldSpec("number", "מספר טלפון", FieldKind.PHONE, required = true),
            FieldSpec("body", "תוכן ההודעה", FieldKind.MULTILINE),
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
    SOCIAL(
        "רשת חברתית", "קישור לפרופיל באינסטגרם, פייסבוק, טיקטוק, יוטיוב ועוד", true,
        listOf(
            FieldSpec(
                "net", "רשת", FieldKind.CHOICE,
                options = listOf(
                    "instagram" to "Instagram", "facebook" to "Facebook", "tiktok" to "TikTok", "youtube" to "YouTube",
                    "x" to "X (טוויטר)", "linkedin" to "LinkedIn", "telegram" to "Telegram", "threads" to "Threads",
                ),
                defaultValue = "instagram",
            ),
            FieldSpec("user", "שם משתמש או קישור", FieldKind.TEXT, "username", required = true),
        ),
        common = false,
    ),
    APP(
        "אפליקציה בחנות", "פותח את דף האפליקציה ב־Google Play או ב־App Store", true,
        listOf(
            FieldSpec("store", "חנות", FieldKind.CHOICE, options = listOf("play" to "Google Play", "apple" to "App Store"), defaultValue = "play"),
            FieldSpec("app", "מזהה האפליקציה או קישור", FieldKind.TEXT, "com.whatsapp  /  id310633997", required = true),
        ),
        common = false,
    ),
    NUMBER(
        "מספר / מוצר", "קוד מוצר, מק״ט או מספר — לברקודים קוויים", false,
        listOf(FieldSpec("value", "ערך", FieldKind.TEXT, required = true)),
        common = false,
    ),
    CRYPTO(
        "תשלום בקריפטו", "כתובת ארנק לקבלת תשלום (ביטקוין, את׳ריום ועוד)", true,
        listOf(
            FieldSpec(
                "coin", "מטבע", FieldKind.CHOICE,
                options = listOf("bitcoin" to "Bitcoin", "ethereum" to "Ethereum", "litecoin" to "Litecoin", "bitcoincash" to "Bitcoin Cash", "dogecoin" to "Dogecoin"),
                defaultValue = "bitcoin",
            ),
            FieldSpec("address", "כתובת הארנק", FieldKind.TEXT, required = true),
            FieldSpec("amount", "סכום (רשות)", FieldKind.DECIMAL),
            FieldSpec("label", "תיאור (רשות)"),
        ),
        common = false,
    ),
    BANK(
        "העברה בנקאית (SEPA)", "תקן EPC האירופי — אפליקציות בנק באירופה ממלאות את ההעברה אוטומטית", true,
        listOf(
            FieldSpec("name", "שם המוטב", FieldKind.TEXT, required = true),
            FieldSpec("iban", "IBAN", FieldKind.TEXT, "DE89 3704 0044 0532 0130 00", required = true),
            FieldSpec("bic", "BIC / SWIFT (רשות)"),
            FieldSpec("amount", "סכום באירו (רשות)", FieldKind.DECIMAL),
            FieldSpec("ref", "הודעה למוטב (רשות)"),
        ),
        common = false,
    ),
    IMAGE(
        "תמונה זעירה", "תמונה קטנה מוטמעת בתוך הברקוד עצמו — בלי אינטרנט. ברקוד מחזיק רק כ־3KB, ולכן התמונה מוקטנת מאוד", true,
        listOf(FieldSpec("image", "תמונה", FieldKind.IMAGE, required = true)),
        common = false,
    );

    companion object {
        val commonOnes = entries.filter { it.common }
        val moreOnes = entries.filter { !it.common }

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
            ContentTemplate.SOCIAL -> {
                val u = g("user").removePrefix("@").trim()
                if (u.startsWith("http", ignoreCase = true)) return BuildResult(u)
                if (u.contains(' ')) return BuildResult(null, "שם משתמש לא יכול להכיל רווחים")
                BuildResult(
                    when (g("net")) {
                        "facebook" -> "https://www.facebook.com/$u"
                        "tiktok" -> "https://www.tiktok.com/@$u"
                        "youtube" -> "https://www.youtube.com/@$u"
                        "x" -> "https://x.com/$u"
                        "linkedin" -> "https://www.linkedin.com/in/$u"
                        "telegram" -> "https://t.me/$u"
                        "threads" -> "https://www.threads.net/@$u"
                        else -> "https://www.instagram.com/$u"
                    },
                )
            }
            ContentTemplate.APP -> {
                val a = g("app")
                if (a.startsWith("http", ignoreCase = true) || a.startsWith("market:")) return BuildResult(a)
                if (g("store") == "apple") {
                    val id = a.removePrefix("id").filter { it.isDigit() }
                    if (id.isEmpty()) return BuildResult(null, "מזהה App Store הוא מספר, למשל id310633997")
                    BuildResult("https://apps.apple.com/app/id$id")
                } else {
                    if (!Regex("^[a-zA-Z][\\w]*(\\.[a-zA-Z][\\w]*)+$").matches(a)) {
                        return BuildResult(null, "מזהה Google Play נראה כך: com.example.app")
                    }
                    BuildResult("https://play.google.com/store/apps/details?id=$a")
                }
            }
            ContentTemplate.CRYPTO -> {
                val addr = g("address").replace(" ", "")
                if (addr.length < 20) return BuildResult(null, "כתובת הארנק קצרה מדי")
                val amount = g("amount").replace(',', '.')
                if (amount.isNotEmpty() && amount.toDoubleOrNull()?.let { it > 0 } != true) return BuildResult(null, "הסכום לא תקין")
                val params = buildList {
                    if (amount.isNotEmpty()) add((if (g("coin") == "ethereum") "value=" else "amount=") + amount)
                    if (g("label").isNotEmpty()) add("label=" + enc(g("label")))
                }
                BuildResult(g("coin").ifEmpty { "bitcoin" } + ":" + addr + if (params.isEmpty()) "" else "?" + params.joinToString("&"))
            }
            ContentTemplate.BANK -> {
                val iban = g("iban").replace(" ", "").uppercase()
                if (!Regex("^[A-Z]{2}[0-9]{2}[A-Z0-9]{11,30}$").matches(iban)) return BuildResult(null, "IBAN לא תקין (2 אותיות, 2 ספרות ואחריהן עד 30 תווים)")
                val amount = g("amount").replace(',', '.')
                val amt = if (amount.isEmpty()) "" else {
                    val d = amount.toDoubleOrNull() ?: return BuildResult(null, "הסכום לא תקין")
                    if (d < 0.01 || d > 999999999.99) return BuildResult(null, "הסכום חייב להיות בין 0.01 ל־999,999,999.99")
                    "EUR" + String.format(java.util.Locale.US, "%.2f", d)
                }
                if (g("name").length > 70) return BuildResult(null, "שם המוטב ארוך מדי (עד 70 תווים)")
                // EPC069-12 ("SEPA QR / GiroCode"), version 002, UTF-8.
                BuildResult(listOf("BCD", "002", "1", "SCT", g("bic").uppercase(), g("name"), iban, amt, "", "", g("ref").take(140)).joinToString("\n").trimEnd())
            }
            ContentTemplate.IMAGE -> BuildResult(g("image"))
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
