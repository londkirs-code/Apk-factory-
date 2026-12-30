package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.Priority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class PolicyTest {
    private fun r(chosen: AlertType, p: Int, i: Intensity, quiet: Boolean = false, custom: CustomAlerts = CustomAlerts(), minute: Int = 600) =
        AlertPolicy.resolve(chosen, p, i, custom, minute, quiet)

    @Test
    fun explicitChoiceWins() {
        assertEquals(AlertType.GENTLE, r(AlertType.GENTLE, Priority.URGENT, Intensity.STRONG))
    }

    @Test
    fun quietHoursAreAlwaysSilent() {
        assertEquals(AlertType.GENTLE, r(AlertType.ALARM, Priority.URGENT, Intensity.STRONG, quiet = true))
    }

    @Test
    fun autoFollowsIntensityAndImportance() {
        assertEquals(AlertType.GENTLE, r(AlertType.AUTO, Priority.LOW, Intensity.STRONG))
        assertEquals(AlertType.NORMAL, r(AlertType.AUTO, Priority.IMPORTANT, Intensity.WEAK))
        assertEquals(AlertType.FULL_SCREEN, r(AlertType.AUTO, Priority.URGENT, Intensity.WEAK))
        assertEquals(AlertType.NORMAL, r(AlertType.AUTO, Priority.REGULAR, Intensity.MEDIUM))
        assertEquals(AlertType.FULL_SCREEN, r(AlertType.AUTO, Priority.IMPORTANT, Intensity.MEDIUM))
        assertEquals(AlertType.FULL_SCREEN, r(AlertType.AUTO, Priority.REGULAR, Intensity.STRONG))
        assertEquals(AlertType.ALARM, r(AlertType.AUTO, Priority.IMPORTANT, Intensity.STRONG))
    }

    @Test
    fun customLoudOnlyInChosenHours() {
        val c = CustomAlerts(important = AlertType.ALARM, loudFrom = 8 * 60, loudTo = 21 * 60)
        assertEquals(AlertType.ALARM, r(AlertType.AUTO, Priority.IMPORTANT, Intensity.CUSTOM, custom = c, minute = 12 * 60))
        assertEquals(AlertType.NORMAL, r(AlertType.AUTO, Priority.IMPORTANT, Intensity.CUSTOM, custom = c, minute = 22 * 60))
    }

    @Test
    fun quietWindowAcrossMidnight() {
        assertTrue(DayClock.inWindow(23 * 60, 22 * 60, 7 * 60))
        assertTrue(DayClock.inWindow(3 * 60, 22 * 60, 7 * 60))
        assertFalse(DayClock.inWindow(12 * 60, 22 * 60, 7 * 60))
        assertTrue(DayClock.inWindow(14 * 60, 13 * 60, 15 * 60))
    }

    @Test
    fun dayEndsAfterMidnight() {
        val night = LocalDateTime.of(2026, 11, 30, 1, 30)
        assertEquals(LocalDate.of(2026, 11, 29), DayClock.logicalToday(night, 3))
        assertEquals(LocalDate.of(2026, 11, 30), DayClock.logicalToday(night, 0))
    }
}
