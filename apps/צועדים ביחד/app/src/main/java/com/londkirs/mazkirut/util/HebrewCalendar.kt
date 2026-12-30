package com.londkirs.mazkirut.util

import java.time.LocalDate

/** A date in the Hebrew calendar. Months: 1 = Nisan ... 7 = Tishrei ... 12 = Adar (Adar I in a leap year), 13 = Adar II. */
data class HebrewDate(val year: Int, val month: Int, val day: Int)

/**
 * Hebrew calendar arithmetic, written from the standard published rules (molad, dehiyyot,
 * 19-year leap cycle). Pure Kotlin so it works offline and is unit-tested.
 */
object HebrewCalendar {
    private const val EPOCH_RD = -1373427L // R.D. of 1 Tishrei, year 1
    private const val RD_OF_UNIX_EPOCH = 719163L // R.D. of 1970-01-01

    fun isLeap(year: Int): Boolean = Math.floorMod(7 * year + 1, 19) < 7

    private fun elapsedDays(year: Int): Long {
        val monthsElapsed = Math.floorDiv(235L * year - 234, 19)
        val partsElapsed = 12084L + 13753L * monthsElapsed
        val day = 29L * monthsElapsed + Math.floorDiv(partsElapsed, 25920)
        return if (Math.floorMod(3 * (day + 1), 7) < 3) day + 1 else day
    }

    private fun yearLengthCorrection(year: Int): Long {
        val ny0 = elapsedDays(year - 1)
        val ny1 = elapsedDays(year)
        val ny2 = elapsedDays(year + 1)
        return when {
            ny2 - ny1 == 356L -> 2
            ny1 - ny0 == 382L -> 1
            else -> 0
        }
    }

    private fun newYearRd(year: Int): Long = EPOCH_RD + elapsedDays(year) + yearLengthCorrection(year)

    fun daysInYear(year: Int): Int = (newYearRd(year + 1) - newYearRd(year)).toInt()

    fun monthsInYear(year: Int): Int = if (isLeap(year)) 13 else 12

    fun daysInMonth(year: Int, month: Int): Int {
        val length = daysInYear(year)
        return when {
            month == 2 || month == 4 || month == 6 || month == 10 || month == 13 -> 29
            month == 12 && !isLeap(year) -> 29
            month == 8 && length % 10 != 5 -> 29 // Heshvan is long only in a "complete" year
            month == 9 && length % 10 == 3 -> 29 // Kislev is short only in a "deficient" year
            else -> 30
        }
    }

    private fun rdFromHebrew(date: HebrewDate): Long {
        var rd = newYearRd(date.year) + date.day - 1
        if (date.month < 7) {
            for (m in 7..monthsInYear(date.year)) rd += daysInMonth(date.year, m)
            for (m in 1 until date.month) rd += daysInMonth(date.year, m)
        } else {
            for (m in 7 until date.month) rd += daysInMonth(date.year, m)
        }
        return rd
    }

    fun toGregorian(date: HebrewDate): LocalDate = LocalDate.ofEpochDay(rdFromHebrew(date) - RD_OF_UNIX_EPOCH)

    fun fromGregorian(date: LocalDate): HebrewDate {
        val rd = date.toEpochDay() + RD_OF_UNIX_EPOCH
        var year = (((rd - EPOCH_RD) * 98496.0) / 35975351.0).toInt() + 1
        while (newYearRd(year + 1) <= rd) year++
        while (newYearRd(year) > rd) year--
        var month = if (rd < rdFromHebrew(HebrewDate(year, 1, 1))) 7 else 1
        while (rd > rdFromHebrew(HebrewDate(year, month, daysInMonth(year, month)))) month++
        val day = (rd - rdFromHebrew(HebrewDate(year, month, 1))).toInt() + 1
        return HebrewDate(year, month, day)
    }

    /**
     * The Gregorian date of a Hebrew day-and-month in a given Hebrew year, for yearly events.
     * Adar in a leap year means Adar II; Adar II in a common year means Adar; day 30 of a
     * 29-day month falls on the 29th.
     */
    fun occurrence(year: Int, month: Int, day: Int): LocalDate {
        val m = when {
            month == 13 && !isLeap(year) -> 12
            month == 12 && isLeap(year) -> 13
            else -> month
        }
        return toGregorian(HebrewDate(year, m, minOf(day, daysInMonth(year, m))))
    }

    // ---- Hebrew-letter formatting ----

    private val monthNames = mapOf(
        1 to "ניסן", 2 to "אייר", 3 to "סיון", 4 to "תמוז", 5 to "אב", 6 to "אלול",
        7 to "תשרי", 8 to "חשוון", 9 to "כסלו", 10 to "טבת", 11 to "שבט", 12 to "אדר", 13 to "אדר ב׳",
    )

    fun monthName(year: Int, month: Int): String =
        if (month == 12 && isLeap(year)) "אדר א׳" else monthNames.getValue(month)

    /** Month name without a specific year (for "every year on ..."). */
    fun monthNameGeneric(month: Int): String = monthNames.getValue(month)

    private val ones = listOf("", "א", "ב", "ג", "ד", "ה", "ו", "ז", "ח", "ט")
    private val tens = listOf("", "י", "כ", "ל", "מ", "נ", "ס", "ע", "פ", "צ")
    private val hundreds = listOf("", "ק", "ר", "ש", "ת")

    /** 15 -> ט״ו, 787 -> תשפ״ז. */
    fun gematria(number: Int): String {
        var n = number % 1000
        val sb = StringBuilder()
        while (n >= 400) { sb.append("ת"); n -= 400 }
        if (n >= 100) { sb.append(hundreds[n / 100]); n %= 100 }
        when (n) {
            15 -> sb.append("טו")
            16 -> sb.append("טז")
            else -> { sb.append(tens[n / 10]); sb.append(ones[n % 10]) }
        }
        val s = sb.toString()
        return if (s.length == 1) "$s׳" else s.dropLast(1) + "״" + s.last()
    }

    /** "ט״ו בכסלו תשפ״ז" (withYear) or "ט״ו בכסלו". */
    fun format(date: HebrewDate, withYear: Boolean = true): String {
        val base = "${gematria(date.day)} ב${monthName(date.year, date.month)}"
        return if (withYear) "$base ${gematria(date.year)}" else base
    }
}
