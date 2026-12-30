package com.londkirs.mazkirut.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinLockTest {
    @Test
    fun hashAndCheck() {
        val salt = PinLock.newSalt()
        val h = PinLock.hash("1234", salt)
        assertTrue(PinLock.matches("1234", salt, h))
        assertFalse(PinLock.matches("1235", salt, h))
        assertNotEquals(h, PinLock.hash("1234", PinLock.newSalt()))
        assertEquals(64, h.length)
    }

    @Test
    fun formatAndWaiting() {
        assertTrue(PinLock.validFormat("1234"))
        assertFalse(PinLock.validFormat("123"))
        assertFalse(PinLock.validFormat("12a4"))
        assertEquals(0, PinLock.waitSeconds(4))
        assertEquals(30, PinLock.waitSeconds(5))
        assertEquals(60, PinLock.waitSeconds(6))
    }
}
