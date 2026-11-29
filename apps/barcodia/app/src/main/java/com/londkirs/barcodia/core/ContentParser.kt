package com.londkirs.barcodia.core

import com.google.zxing.BarcodeFormat
import com.google.zxing.Result
import com.google.zxing.client.result.AddressBookParsedResult
import com.google.zxing.client.result.CalendarParsedResult
import com.google.zxing.client.result.EmailAddressParsedResult
import com.google.zxing.client.result.GeoParsedResult
import com.google.zxing.client.result.ISBNParsedResult
import com.google.zxing.client.result.ProductParsedResult
import com.google.zxing.client.result.ResultParser
import com.google.zxing.client.result.SMSParsedResult
import com.google.zxing.client.result.TelParsedResult
import com.google.zxing.client.result.URIParsedResult
import com.google.zxing.client.result.VINParsedResult
import com.google.zxing.client.result.WifiParsedResult
import com.londkirs.barcodia.model.BarcodeType
import java.text.DateFormat
import java.util.Date
import java.util.Locale

enum class ContentKind(val label: String) {
    URL("קישור"), WIFI("רשת Wi‑Fi"), CONTACT("איש קשר"), EMAIL("אימייל"), SMS("הודעת SMS"),
    PHONE("טלפון"), GEO("מיקום"), EVENT("אירוע"), PRODUCT("מוצר"), ISBN("ספר (ISBN)"),
    VIN("מספר שלדה (VIN)"), CRYPTO("תשלום בקריפטו"), PAYMENT("העברה בנקאית"), IMAGE("תמונה"),
    TEXT("טקסט"), NUMBER("מספר"),
}

sealed class ContentAction(val label: String) {
    class OpenUrl(val url: String) : ContentAction("פתיחת הקישור")
    class Dial(val number: String) : ContentAction("חיוג")
    class Sms(val number: String, val body: String) : ContentAction("שליחת SMS")
    class Email(val to: String, val subject: String, val body: String) : ContentAction("כתיבת אימייל")
    class AddContact(
        val name: String, val phone: String, val email: String, val org: String,
        val title: String, val address: String, val note: String, val url: String,
    ) : ContentAction("הוספה לאנשי הקשר")
    class Wifi(val ssid: String, val password: String, val encryption: String, val hidden: Boolean) :
        ContentAction("התחברות לרשת")
    class CopyPassword(val password: String) : ContentAction("העתקת הסיסמה")
    class CopyValue(val value: String, label: String) : ContentAction(label)
    class AddEvent(
        val title: String, val start: Long, val end: Long, val allDay: Boolean,
        val location: String, val description: String,
    ) : ContentAction("הוספה ליומן")
    class OpenMap(val lat: Double, val lon: Double, val query: String) : ContentAction("פתיחה במפה")
    class WebSearch(val query: String) : ContentAction("חיפוש ברשת")
}

data class ParsedContent(
    val kind: ContentKind,
    val headline: String,
    val fields: List<Pair<String, String>>,
    val actions: List<ContentAction>,
)

object ContentParser {

    private fun zxFormat(type: BarcodeType): BarcodeFormat = type.writeFormat ?: when (type) {
        BarcodeType.DATA_BAR -> BarcodeFormat.RSS_14
        BarcodeType.DATA_BAR_EXPANDED -> BarcodeFormat.RSS_EXPANDED
        BarcodeType.MAXICODE -> BarcodeFormat.MAXICODE
        else -> BarcodeFormat.QR_CODE
    }

    private fun fmt(ms: Long, allDay: Boolean): String {
        val loc = Locale("iw")
        val f = if (allDay) DateFormat.getDateInstance(DateFormat.FULL, loc)
        else DateFormat.getDateTimeInstance(DateFormat.FULL, DateFormat.SHORT, loc)
        return f.format(Date(ms))
    }

    private fun arr(a: Array<String>?): String = a?.filter { it.isNotBlank() }?.joinToString(", ").orEmpty()

    private val cryptoSchemes = mapOf(
        "bitcoin" to "Bitcoin", "ethereum" to "Ethereum", "litecoin" to "Litecoin",
        "bitcoincash" to "Bitcoin Cash", "dogecoin" to "Dogecoin", "monero" to "Monero",
    )

    /** Decodes the bytes of an image embedded as a data URI ("data:image/…;base64,…"). */
    fun embeddedImage(text: String): ByteArray? {
        if (!text.startsWith("data:image/", ignoreCase = true)) return null
        val comma = text.indexOf(',')
        if (comma < 0 || !text.substring(0, comma).contains("base64", true)) return null
        return runCatching { android.util.Base64.decode(text.substring(comma + 1), android.util.Base64.DEFAULT) }.getOrNull()
    }

    fun parse(text: String, type: BarcodeType): ParsedContent {
        // Formats ZXing does not know: embedded images, crypto payment URIs and SEPA (EPC) transfers.
        embeddedImage(text)?.let { bytes ->
            val mime = text.substringAfter("data:").substringBefore(';')
            return ParsedContent(
                ContentKind.IMAGE, "תמונה מוטמעת",
                listOf("סוג" to mime, "גודל" to "${bytes.size} בתים"), emptyList(),
            )
        }
        val scheme = text.substringBefore(':', "").lowercase()
        cryptoSchemes[scheme]?.let { coin ->
            val rest = text.substringAfter(':').removePrefix("//")
            val addr = rest.substringBefore('?')
            val query = rest.substringAfter('?', "").split('&').mapNotNull {
                val k = it.substringBefore('=', ""); if (k.isEmpty()) null else k.lowercase() to
                    runCatching { java.net.URLDecoder.decode(it.substringAfter('='), "UTF-8") }.getOrDefault(it.substringAfter('='))
            }.toMap()
            val f = mutableListOf("מטבע" to coin, "כתובת" to addr)
            (query["amount"] ?: query["value"])?.let { f += "סכום" to it }
            query["label"]?.let { f += "תיאור" to it }
            query["message"]?.let { f += "הודעה" to it }
            return ParsedContent(
                ContentKind.CRYPTO, coin, f,
                listOf(ContentAction.OpenUrl(text), ContentAction.CopyValue(addr, "העתקת הכתובת")),
            )
        }
        if (text.startsWith("BCD\n") || text.startsWith("BCD\r\n")) {
            val l = text.lines().map { it.trim() }
            val f = mutableListOf<Pair<String, String>>()
            l.getOrNull(5)?.takeIf { it.isNotEmpty() }?.let { f += "מוטב" to it }
            l.getOrNull(6)?.takeIf { it.isNotEmpty() }?.let { f += "IBAN" to it }
            l.getOrNull(4)?.takeIf { it.isNotEmpty() }?.let { f += "BIC" to it }
            l.getOrNull(7)?.takeIf { it.isNotEmpty() }?.let { f += "סכום" to it.replace("EUR", "€ ") }
            (l.getOrNull(10)?.takeIf { it.isNotEmpty() } ?: l.getOrNull(9)?.takeIf { it.isNotEmpty() })?.let { f += "הודעה" to it }
            return ParsedContent(
                ContentKind.PAYMENT, l.getOrNull(5).orEmpty().ifEmpty { "העברה בנקאית" }, f,
                listOfNotNull(l.getOrNull(6)?.takeIf { it.isNotEmpty() }?.let { ContentAction.CopyValue(it, "העתקת ה־IBAN") }),
            )
        }
        val parsed = runCatching { ResultParser.parseResult(Result(text, null, null, zxFormat(type))) }.getOrNull()
        val fields = mutableListOf<Pair<String, String>>()
        fun add(label: String, value: String?) { if (!value.isNullOrBlank()) fields += label to value.trim() }

        when (parsed) {
            is URIParsedResult -> {
                val uri = parsed.getURI()
                add("כתובת", uri)
                val host = runCatching { java.net.URI(uri).host }.getOrNull()
                add("אתר", host)
                if (uri.startsWith("http://", ignoreCase = true)) add("אבטחה", "חיבור לא מוצפן (http)")
                if (parsed.isPossiblyMaliciousURI()) add("אזהרה", "הקישור נראה חשוד — בדקו אותו לפני שפותחים")
                val headline = if (host == "wa.me" || host == "api.whatsapp.com") "וואטסאפ" else host ?: uri
                return ParsedContent(ContentKind.URL, headline, fields, listOf(ContentAction.OpenUrl(uri)))
            }
            is WifiParsedResult -> {
                val enc = parsed.getNetworkEncryption().orEmpty()
                add("שם הרשת", parsed.getSsid())
                add("אבטחה", if (enc.isBlank() || enc.equals("nopass", true)) "ללא סיסמה" else enc)
                add("סיסמה", parsed.getPassword())
                if (parsed.isHidden()) add("רשת מוסתרת", "כן")
                val actions = mutableListOf<ContentAction>(
                    ContentAction.Wifi(parsed.getSsid().orEmpty(), parsed.getPassword().orEmpty(), enc, parsed.isHidden()),
                )
                if (!parsed.getPassword().isNullOrEmpty()) actions += ContentAction.CopyPassword(parsed.getPassword())
                return ParsedContent(ContentKind.WIFI, parsed.getSsid().orEmpty(), fields, actions)
            }
            is AddressBookParsedResult -> {
                val name = arr(parsed.getNames())
                add("שם", name)
                add("טלפון", arr(parsed.getPhoneNumbers()))
                add("אימייל", arr(parsed.getEmails()))
                add("ארגון", parsed.getOrg())
                add("תפקיד", parsed.getTitle())
                add("כתובת", arr(parsed.getAddresses()))
                add("אתר", arr(parsed.getURLs()))
                add("הערה", parsed.getNote())
                add("יום הולדת", parsed.getBirthday())
                val phone = parsed.getPhoneNumbers()?.firstOrNull().orEmpty()
                val email = parsed.getEmails()?.firstOrNull().orEmpty()
                val actions = mutableListOf<ContentAction>(
                    ContentAction.AddContact(
                        name, phone, email, parsed.getOrg().orEmpty(), parsed.getTitle().orEmpty(),
                        parsed.getAddresses()?.firstOrNull().orEmpty(), parsed.getNote().orEmpty(),
                        parsed.getURLs()?.firstOrNull().orEmpty(),
                    ),
                )
                if (phone.isNotEmpty()) actions += ContentAction.Dial(phone)
                if (email.isNotEmpty()) actions += ContentAction.Email(email, "", "")
                parsed.getURLs()?.firstOrNull()?.let { actions += ContentAction.OpenUrl(it) }
                return ParsedContent(ContentKind.CONTACT, name.ifEmpty { "איש קשר" }, fields, actions)
            }
            is EmailAddressParsedResult -> {
                val to = arr(parsed.getTos())
                add("אל", to)
                add("עותק", arr(parsed.getCCs()))
                add("נושא", parsed.getSubject())
                add("תוכן", parsed.getBody())
                return ParsedContent(
                    ContentKind.EMAIL, to, fields,
                    listOf(ContentAction.Email(to, parsed.getSubject().orEmpty(), parsed.getBody().orEmpty())),
                )
            }
            is SMSParsedResult -> {
                val num = arr(parsed.getNumbers())
                add("אל", num)
                add("תוכן", parsed.getBody())
                return ParsedContent(
                    ContentKind.SMS, num, fields,
                    listOf(
                        ContentAction.Sms(parsed.getNumbers()?.firstOrNull().orEmpty(), parsed.getBody().orEmpty()),
                        ContentAction.Dial(parsed.getNumbers()?.firstOrNull().orEmpty()),
                    ),
                )
            }
            is TelParsedResult -> {
                add("מספר", parsed.getNumber())
                return ParsedContent(
                    ContentKind.PHONE, parsed.getNumber().orEmpty(), fields,
                    listOf(ContentAction.Dial(parsed.getNumber().orEmpty()), ContentAction.Sms(parsed.getNumber().orEmpty(), "")),
                )
            }
            is GeoParsedResult -> {
                val label = geoLabel(parsed.getQuery())
                add("קו רוחב", parsed.getLatitude().toString())
                add("קו אורך", parsed.getLongitude().toString())
                if (parsed.getAltitude() != 0.0) add("גובה", "${parsed.getAltitude()} מ׳")
                add("שם", label)
                return ParsedContent(
                    ContentKind.GEO, label.ifBlank { "${parsed.getLatitude()}, ${parsed.getLongitude()}" },
                    fields, listOf(ContentAction.OpenMap(parsed.getLatitude(), parsed.getLongitude(), label)),
                )
            }
            is CalendarParsedResult -> {
                add("אירוע", parsed.getSummary())
                if (parsed.getStartTimestamp() > 0) add("התחלה", fmt(parsed.getStartTimestamp(), parsed.isStartAllDay()))
                if (parsed.getEndTimestamp() > 0) add("סיום", fmt(parsed.getEndTimestamp(), parsed.isEndAllDay()))
                add("מקום", parsed.getLocation())
                add("מארגן", parsed.getOrganizer())
                add("תיאור", parsed.getDescription())
                val start = parsed.getStartTimestamp()
                val end = parsed.getEndTimestamp().takeIf { it > 0 } ?: (start + 3_600_000L)
                return ParsedContent(
                    ContentKind.EVENT, parsed.getSummary().orEmpty().ifEmpty { "אירוע" }, fields,
                    listOf(
                        ContentAction.AddEvent(
                            parsed.getSummary().orEmpty(), start, end, parsed.isStartAllDay(),
                            parsed.getLocation().orEmpty(), parsed.getDescription().orEmpty(),
                        ),
                    ),
                )
            }
            is ISBNParsedResult -> {
                add("ISBN", parsed.getISBN())
                return ParsedContent(ContentKind.ISBN, parsed.getISBN(), fields, listOf(ContentAction.WebSearch("ISBN " + parsed.getISBN())))
            }
            is ProductParsedResult -> {
                add("קוד מוצר", parsed.getProductID())
                prefixCountry(parsed.getNormalizedProductID())?.let { add("ארגון GS1 מנפיק", it) }
                return ParsedContent(ContentKind.PRODUCT, parsed.getProductID(), fields, listOf(ContentAction.WebSearch(parsed.getProductID())))
            }
            is VINParsedResult -> {
                add("VIN", parsed.getVIN())
                add("יצרן (WMI)", parsed.getWorldManufacturerID())
                if (parsed.getModelYear() > 0) add("שנת דגם", parsed.getModelYear().toString())
                add("מדינה", parsed.getCountryCode())
                return ParsedContent(ContentKind.VIN, parsed.getVIN(), fields, listOf(ContentAction.WebSearch("VIN " + parsed.getVIN())))
            }
            else -> {}
        }
        val isNumber = text.isNotEmpty() && text.all { it.isDigit() }
        val kind = if (isNumber) ContentKind.NUMBER else ContentKind.TEXT
        val headline = text.lineSequence().firstOrNull().orEmpty().take(80)
        // Plain text/numbers: copy & share are offered by the screen; web search only for product-like numbers.
        val actions = if (isNumber && text.length in 8..14) listOf<ContentAction>(ContentAction.WebSearch(text)) else emptyList()
        return ParsedContent(kind, headline, fields, actions)
    }

    /** Extracts a readable place name from a geo URI query such as "q=31.7,35.2(My%20place)". */
    private fun geoLabel(query: String?): String {
        if (query.isNullOrBlank()) return ""
        var q: String = query
        q.split('&').firstOrNull { it.startsWith("q=") }?.let { q = it.removePrefix("q=") }
        val open = q.indexOf('(')
        val close = q.lastIndexOf(')')
        if (open >= 0 && close > open) q = q.substring(open + 1, close)
        else if (Regex("^-?[0-9.]+,-?[0-9.]+$").matches(q)) return ""
        return runCatching { java.net.URLDecoder.decode(q, "UTF-8") }.getOrDefault(q).trim()
    }

    /** Rough GS1 prefix → issuing country, for the most common prefixes. */
    fun prefixCountry(gtin: String?): String? {
        if (gtin.isNullOrEmpty() || gtin.length < 12) return null
        val code = if (gtin.length == 12) "0$gtin" else gtin
        val p = code.take(3).toIntOrNull() ?: return null
        return when (p) {
            in 0..19, in 30..39, in 60..139 -> "ארה״ב / קנדה"
            in 300..379 -> "צרפת"
            in 400..440 -> "גרמניה"
            in 450..459, in 490..499 -> "יפן"
            in 460..469 -> "רוסיה"
            in 500..509 -> "בריטניה"
            in 540..549 -> "בלגיה / לוקסמבורג"
            in 570..579 -> "דנמרק"
            in 690..699 -> "סין"
            729 -> "ישראל"
            in 730..739 -> "שוודיה"
            in 760..769 -> "שווייץ"
            in 800..839 -> "איטליה"
            in 840..849 -> "ספרד"
            869 -> "טורקיה"
            in 870..879 -> "הולנד"
            880 -> "דרום קוריאה"
            890 -> "הודו"
            in 900..919 -> "אוסטריה"
            in 930..939 -> "אוסטרליה"
            in 940..949 -> "ניו זילנד"
            in 978..979 -> "ספר (ISBN)"
            else -> null
        }
    }
}
