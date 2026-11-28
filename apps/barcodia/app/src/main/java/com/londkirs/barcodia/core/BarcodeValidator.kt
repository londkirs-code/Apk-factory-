package com.londkirs.barcodia.core

import com.londkirs.barcodia.model.BarcodeType

/** Result of checking user input against the rules of a barcode symbology. */
data class Prepared(
    /** Content that can be encoded, or null when the input is invalid. */
    val content: String?,
    /** Human-friendly (Hebrew) explanation of what is wrong. */
    val error: String? = null,
    /** Informational note, e.g. "check digit 7 was added automatically". */
    val note: String? = null,
)

object BarcodeValidator {

    private const val CODE39_CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ-. $/+%"
    private const val CODABAR_BODY = "0123456789-$:/.+"

    fun prepare(type: BarcodeType, raw: String): Prepared {
        val input = raw.trim()
        if (input.isEmpty()) return Prepared(null, "יש להזין תוכן כדי ליצור ברקוד")
        return when (type) {
            BarcodeType.EAN_13 -> product(input, 13, "EAN‑13")
            BarcodeType.EAN_8 -> product(input, 8, "EAN‑8")
            BarcodeType.UPC_A -> product(input, 12, "UPC‑A")
            BarcodeType.UPC_E -> upcE(input)
            BarcodeType.ITF -> itf(input)
            BarcodeType.CODE_39 -> code39(input)
            BarcodeType.CODE_93, BarcodeType.CODE_128 -> ascii(raw.trimEnd('\n'), type)
            BarcodeType.CODABAR -> codabar(input)
            BarcodeType.QR_CODE, BarcodeType.AZTEC, BarcodeType.DATA_MATRIX, BarcodeType.PDF_417 -> matrix(raw, type)
            else -> Prepared(null, "אי אפשר ליצור ברקוד מסוג ${type.hebName} — אפשר רק לסרוק אותו")
        }
    }

    // ---------- product codes (EAN / UPC) ----------

    /** Standard GS1 mod-10 check digit for the given digits (without the check digit). */
    fun checkDigit(body: String): Int {
        var sum = 0
        body.reversed().forEachIndexed { i, c ->
            val d = c - '0'
            sum += if (i % 2 == 0) d * 3 else d
        }
        return (10 - sum % 10) % 10
    }

    private fun product(input: String, length: Int, name: String): Prepared {
        val digits = input.replace(" ", "").replace("-", "")
        if (!digits.all { it.isDigit() }) {
            return Prepared(null, "$name יכול להכיל ספרות בלבד")
        }
        return when (digits.length) {
            length - 1 -> {
                val cd = checkDigit(digits)
                Prepared(digits + cd, note = "ספרת הביקורת $cd חושבה והוספה אוטומטית")
            }
            length -> {
                val expected = checkDigit(digits.dropLast(1))
                if (digits.last() - '0' == expected) Prepared(digits)
                else Prepared(null, "ספרת הביקורת שגויה: הספרה האחרונה צריכה להיות $expected (או הזינו ${length - 1} ספרות בלבד)")
            }
            else -> Prepared(null, "$name צריך ${length - 1} ספרות (ספרת הביקורת תתווסף) או $length ספרות. הוזנו ${digits.length}")
        }
    }

    /** Expands a UPC-E body (number system + 6 digits) to its UPC-A equivalent without the check digit. */
    fun upcEToUpcA(sevenDigits: String): String {
        val ns = sevenDigits[0]
        val d = sevenDigits.substring(1)
        val manufacturerProduct = when (d[5]) {
            '0', '1', '2' -> d.substring(0, 2) + d[5] + "0000" + d.substring(2, 5)
            '3' -> d.substring(0, 3) + "00000" + d.substring(3, 5)
            '4' -> d.substring(0, 4) + "00000" + d[4]
            else -> d.substring(0, 5) + "0000" + d[5]
        }
        return ns + manufacturerProduct
    }

    private fun upcE(input: String): Prepared {
        val digits = input.replace(" ", "")
        if (!digits.all { it.isDigit() }) return Prepared(null, "UPC‑E יכול להכיל ספרות בלבד")
        if (digits.length != 7 && digits.length != 8) {
            return Prepared(null, "UPC‑E צריך 7 ספרות (ספרת הביקורת תתווסף) או 8 ספרות. הוזנו ${digits.length}")
        }
        if (digits[0] != '0' && digits[0] != '1') return Prepared(null, "ב־UPC‑E הספרה הראשונה חייבת להיות 0 או 1")
        val body = digits.substring(0, 7)
        val cd = checkDigit(upcEToUpcA(body))
        return if (digits.length == 7) Prepared(body + cd, note = "ספרת הביקורת $cd חושבה והוספה אוטומטית")
        else if (digits[7] - '0' == cd) Prepared(digits)
        else Prepared(null, "ספרת הביקורת שגויה: הספרה האחרונה צריכה להיות $cd")
    }

    // ---------- other linear codes ----------

    private fun itf(input: String): Prepared {
        val digits = input.replace(" ", "")
        if (!digits.all { it.isDigit() }) return Prepared(null, "ITF יכול להכיל ספרות בלבד")
        if (digits.length > 80) return Prepared(null, "ITF מוגבל ל־80 ספרות")
        if (digits.length % 2 != 0) {
            return Prepared(null, "ב־ITF מספר הספרות חייב להיות זוגי (הוזנו ${digits.length}). אפשר להוסיף 0 בהתחלה")
        }
        if (digits.length < 2) return Prepared(null, "ITF צריך לפחות 2 ספרות")
        return Prepared(digits)
    }

    private fun code39(input: String): Prepared {
        val upper = input.uppercase()
        val bad = upper.filter { it !in CODE39_CHARS }.toSet()
        if (bad.isNotEmpty()) {
            return Prepared(null, "תווים שאינם נתמכים בקוד 39: ${bad.joinToString(" ")}. מותר: A–Z, 0–9, רווח ו־- . \$ / + %")
        }
        if (upper.length > 80) return Prepared(null, "התוכן ארוך מדי לקוד 39 (עד 80 תווים)")
        return Prepared(upper, note = if (upper != input) "האותיות הומרו לאותיות גדולות (קוד 39 תומך רק בהן)" else null)
    }

    private fun ascii(input: String, type: BarcodeType): Prepared {
        val text = input.trim()
        val bad = text.filter { it.code > 126 || (it.code < 32) }.toSet()
        if (bad.isNotEmpty()) {
            return Prepared(null, "${type.hebName} תומך רק באותיות באנגלית, ספרות וסימנים. לטקסט בעברית בחרו QR, Aztec, Data Matrix או PDF417")
        }
        if (text.length > 80) return Prepared(null, "התוכן ארוך מדי לברקוד קווי (עד 80 תווים). לתוכן ארוך בחרו QR")
        return Prepared(text)
    }

    private fun codabar(input: String): Prepared {
        var s = input.uppercase().replace(" ", "")
        val guards = "ABCD"
        val hasStart = s.isNotEmpty() && s.first() in guards
        val hasEnd = s.length > 1 && s.last() in guards
        val body = s.trimStart { it in guards }.trimEnd { it in guards }
        if (body.isEmpty()) return Prepared(null, "יש להזין לפחות ספרה אחת")
        val bad = body.filter { it !in CODABAR_BODY }.toSet()
        if (bad.isNotEmpty()) return Prepared(null, "תווים שאינם נתמכים בקודבר: ${bad.joinToString(" ")}. מותר: 0–9 ו־- \$ : / . +")
        var note: String? = null
        if (!hasStart || !hasEnd) {
            s = "A${body}A"
            note = "נוספו תווי פתיחה וסגירה A"
        }
        return Prepared(s, note = note)
    }

    // ---------- 2D codes ----------

    private fun utf8Size(s: String) = s.toByteArray(Charsets.UTF_8).size

    private fun matrix(raw: String, type: BarcodeType): Prepared {
        val text = raw.trimEnd()
        if (text.isBlank()) return Prepared(null, "יש להזין תוכן כדי ליצור ברקוד")
        val size = utf8Size(text)
        val limit = when (type) {
            BarcodeType.QR_CODE -> 2953
            BarcodeType.AZTEC -> 1900
            BarcodeType.DATA_MATRIX -> 1550
            else -> 1100 // PDF417
        }
        if (size > limit) {
            return Prepared(null, "התוכן ארוך מדי ל־${type.hebName}: $size בתים מתוך $limit אפשריים. קצרו את הטקסט או בחרו QR")
        }
        val note = if (size > limit * 0.6) "תוכן ארוך יוצר קוד צפוף — הדפיסו אותו בגודל גדול כדי שייסרק בקלות" else null
        return Prepared(text, note = note)
    }
}
