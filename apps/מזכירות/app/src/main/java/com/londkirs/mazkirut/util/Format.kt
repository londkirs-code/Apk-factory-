package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.HEBREW
import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.Priority
import com.londkirs.mazkirut.data.model.Task
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object Format {
    private val longFmt = DateTimeFormatter.ofPattern("EEEE, d 'ב'MMMM", HEBREW)
    private val shortFmt = DateTimeFormatter.ofPattern("EEE, d 'ב'MMMM", HEBREW)
    private val yearFmt = DateTimeFormatter.ofPattern("d 'ב'MMMM yyyy", HEBREW)

    /** "45 דק'", "שעה", "שעה ו־20 דק'", "3 שעות". */
    fun duration(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        val hours = when (h) { 0 -> ""; 1 -> "שעה"; 2 -> "שעתיים"; else -> "$h שעות" }
        return when {
            h == 0 -> "$m דק'"
            m == 0 -> hours
            else -> "$hours ו־$m דק'"
        }
    }

    fun time(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)

    fun longDate(date: LocalDate): String = longFmt.format(date)

    /** "ט״ו בכסלו תשפ״ז" for the given (already sunset-adjusted) day. */
    fun hebrewDate(day: LocalDate, withYear: Boolean = true): String =
        HebrewCalendar.format(HebrewCalendar.fromGregorian(day), withYear)

    /** Shown next to dates more than a week away: "(ט״ו בכסלו)". Turned on in settings. */
    var showHebrewForFarDates: Boolean = true

    fun date(epochDay: Long, today: LocalDate = LocalDate.now()): String {
        val date = LocalDate.ofEpochDay(epochDay)
        return when (epochDay - today.toEpochDay()) {
            0L -> "היום"
            1L -> "מחר"
            -1L -> "אתמול"
            else -> {
                val g = if (date.year == today.year) shortFmt.format(date) else yearFmt.format(date)
                if (showHebrewForFarDates && kotlin.math.abs(epochDay - today.toEpochDay()) > 7)
                    "$g (${hebrewDate(date, withYear = false)})" else g
            }
        }
    }

    /** "היום, 14:30" / "מחר" / "" when there is no date. */
    fun dueLabel(task: Task, today: LocalDate = LocalDate.now()): String {
        val date = task.dueDate
        val time = task.dueTime
        return when {
            date != null && time != null -> "${date(date, today)}, ${time(time)}"
            date != null -> date(date, today)
            else -> ""
        }
    }

    fun alertName(type: AlertType) = when (type) {
        AlertType.AUTO -> "אוטומטי"
        AlertType.GENTLE -> "עדינה"
        AlertType.NORMAL -> "רגילה"
        AlertType.FULL_SCREEN -> "מסך מלא"
        AlertType.ALARM -> "שעון מעורר"
    }

    fun alertDescription(type: AlertType) = when (type) {
        AlertType.AUTO -> "לפי החשיבות ועוצמת המזכיר"
        AlertType.GENTLE -> "בלי צליל, רק בשורת ההתראות"
        AlertType.NORMAL -> "צליל ורטט"
        AlertType.FULL_SCREEN -> "נפתחת על כל המסך ומחכה לתגובה"
        AlertType.ALARM -> "מצלצלת עד שמגיבים"
    }

    fun priorityName(priority: Int) = when (priority) {
        Priority.IMPORTANT -> "חשובה"
        Priority.URGENT -> "דחופה"
        Priority.LOW -> "נמוכה"
        else -> "רגילה"
    }

    val remindBeforeOptions = listOf(0, 5, 15, 30, 60, 120, 1440)

    fun remindBefore(minutes: Int) = when (minutes) {
        0 -> "בזמן המשימה"
        60 -> "שעה לפני"
        120 -> "שעתיים לפני"
        1440 -> "יום לפני"
        else -> "$minutes דקות לפני"
    }
}
