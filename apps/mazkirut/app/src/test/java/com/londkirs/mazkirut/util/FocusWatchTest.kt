package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.util.FocusWatch.Event
import com.londkirs.mazkirut.util.FocusWatch.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusWatchTest {
    private val min = 60_000L
    private fun fg(pkg: String, at: Long) = Event(pkg, Kind.FOREGROUND, at)

    @Test
    fun sessionStartsWhenAppComesToFront() {
        val s = FocusWatch.current(listOf(fg("a", 0), fg("b", 5 * min)))
        assertEquals(FocusWatch.Session("b", 5 * min), s)
    }

    @Test
    fun shortVisitElsewhereKeepsTheSession() {
        val s = FocusWatch.current(listOf(fg("video", 0), fg("chat", 10 * min), fg("video", 10 * min + 20_000)))
        assertEquals(FocusWatch.Session("video", 0), s)
    }

    @Test
    fun longVisitElsewhereStartsANewSession() {
        val s = FocusWatch.current(listOf(fg("video", 0), fg("chat", 10 * min), fg("video", 12 * min)))
        assertEquals(FocusWatch.Session("video", 12 * min), s)
    }

    @Test
    fun screenOffEndsTheSession() {
        assertNull(FocusWatch.current(listOf(fg("video", 0), Event("", Kind.SCREEN_OFF, min))))
        val s = FocusWatch.current(listOf(fg("video", 0), Event("", Kind.SCREEN_OFF, min), fg("video", 2 * min)))
        assertEquals(2 * min, s!!.since)
    }

    @Test
    fun ignoredAppsDoNotBreakIt() {
        val s = FocusWatch.current(listOf(fg("video", 0), fg("launcher", 3 * min), fg("video", 3 * min + 1000)), ignored = setOf("launcher"))
        assertEquals(FocusWatch.Session("video", 0), s)
    }

    @Test
    fun showRules() {
        val s = FocusWatch.Session("video", 0)
        assertTrue(FocusWatch.shouldShow(s, 21 * min, setOf("video"), 20, 0, -1))
        assertFalse("too early", FocusWatch.shouldShow(s, 19 * min, setOf("video"), 20, 0, -1))
        assertFalse("not watched", FocusWatch.shouldShow(s, 30 * min, setOf("other"), 20, 0, -1))
        assertFalse("snoozed", FocusWatch.shouldShow(s, 30 * min, setOf("video"), 20, 40 * min, -1))
        assertFalse("already shown", FocusWatch.shouldShow(s, 30 * min, setOf("video"), 20, 0, 0))
    }
}
