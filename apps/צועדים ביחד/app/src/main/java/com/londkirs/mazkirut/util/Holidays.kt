package com.londkirs.mazkirut.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Shabbat and the Torah holidays (no work days), in Israel or abroad (second day). Plus the quiet
 * window from candle lighting until nightfall. Pure Kotlin, unit-tested.
 */
object Holidays {
    /** Holiday name for a date, or null. Month numbers as in [HebrewCalendar] (7 = Tishrei, 1 = Nisan). */
    fun yomTov(date: LocalDate, abroad: Boolean): String? {
        val h = HebrewCalendar.fromGregorian(date)
        return when (h.month to h.day) {
            7 to 1, 7 to 2 -> "ראש השנה"
            7 to 10 -> "יום כיפור"
            7 to 15 -> "סוכות"
            7 to 16 -> if (abroad) "סוכות" else null
            7 to 22 -> "שמיני עצרת"
            7 to 23 -> if (abroad) "שמחת תורה" else null
            1 to 15 -> "פסח"
            1 to 16 -> if (abroad) "פסח" else null
            1 to 21 -> "שביעי של פסח"
            1 to 22 -> if (abroad) "אחרון של פסח" else null
            3 to 6 -> "שבועות"
            3 to 7 -> if (abroad) "שבועות" else null
            else -> null
        }
    }

    fun isHoly(date: LocalDate, abroad: Boolean): Boolean = date.dayOfWeek == DayOfWeek.SATURDAY || yomTov(date, abroad) != null

    /** Whether all sound should stop now: from candle lighting before a holy day until it ends. */
    fun quietNow(now: LocalDateTime, place: Place, zone: ZoneId, abroad: Boolean): Boolean {
        val today = now.toLocalDate()
        val t = now.toLocalTime()
        if (isHoly(today, abroad)) {
            val end = Zmanim.day(today, place, zone).tzeit ?: LocalTime.of(20, 0)
            if (t.isBefore(end) || isHoly(today.plusDays(1), abroad)) return true
        }
        if (isHoly(today.plusDays(1), abroad)) {
            val candles = Zmanim.day(today, place, zone).candles ?: LocalTime.of(17, 0)
            if (!t.isBefore(candles)) return true
        }
        return false
    }

    /** The moment the current quiet ends (nightfall after the last holy day). */
    fun quietEnds(now: LocalDateTime, place: Place, zone: ZoneId, abroad: Boolean): LocalDateTime {
        var day = now.toLocalDate()
        if (!isHoly(day, abroad)) day = day.plusDays(1)
        while (isHoly(day.plusDays(1), abroad)) day = day.plusDays(1)
        val end = Zmanim.day(day, place, zone).tzeit ?: LocalTime.of(20, 0)
        return day.atTime(end).plusMinutes(5)
    }

    /** The next holy day from today (for "שבת/חג הקרוב"). */
    fun nextHoly(from: LocalDate, abroad: Boolean): LocalDate {
        var d = from
        while (!isHoly(d, abroad)) d = d.plusDays(1)
        return d
    }

    /** Convenience for receivers: is it quiet now under these settings? */
    fun quietNow(settings: com.londkirs.mazkirut.data.model.AppSettings): Boolean =
        settings.shabbatQuiet && quietNow(LocalDateTime.now(), Places.byName(settings.placeName), ZoneId.systemDefault(), settings.abroad)
}
