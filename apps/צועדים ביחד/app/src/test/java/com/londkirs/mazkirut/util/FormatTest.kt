package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.Task
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FormatTest {
    private val today = LocalDate.of(2026, 11, 29)

    @Test
    fun relativeDatesInHebrew() {
        assertEquals("היום", Format.date(today.toEpochDay(), today))
        assertEquals("מחר", Format.date(today.plusDays(1).toEpochDay(), today))
        assertEquals("אתמול", Format.date(today.minusDays(1).toEpochDay(), today))
    }

    @Test
    fun timeIsTwentyFourHourWithLeadingZero() {
        assertEquals("09:05", Format.time(9 * 60 + 5))
        assertEquals("00:00", Format.time(0))
    }

    @Test
    fun dueLabelCombinesDateAndTime() {
        val t = Task(title = "x", dueDate = today.plusDays(1).toEpochDay(), dueTime = 17 * 60)
        assertEquals("מחר, 17:00", Format.dueLabel(t, today))
        assertEquals("", Format.dueLabel(Task(title = "x"), today))
    }

    @Test
    fun remindBeforeLabels() {
        assertEquals("בזמן המשימה", Format.remindBefore(0))
        assertEquals("15 דקות לפני", Format.remindBefore(15))
        assertEquals("יום לפני", Format.remindBefore(1440))
    }
}
