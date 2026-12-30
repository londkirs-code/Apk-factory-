package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.AlertType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MembersTest {
    @Test
    fun membersRoundTrip() {
        val m = mapOf("u2" to "נועה כהן", "u1" to "אני")
        assertEquals(m, Members.decode(Members.encode(m)))
        assertEquals(emptyMap<String, String>(), Members.decode(""))
        assertEquals(mapOf("a" to "x=y"), Members.decode("a=x=y"))
    }

    @Test
    fun pairIdIsTheSameFromBothSides() {
        assertEquals(Members.pairId("b", "a"), Members.pairId("a", "b"))
        assertEquals("a_b", Members.pairId("b", "a"))
        assertEquals("b", Members.otherOf("a_b", "a"))
        assertEquals("a", Members.otherOf("a_b", "b"))
        assertNull(Members.otherOf("a_b", "c"))
    }

    @Test
    fun receiverCeilingWins() {
        assertEquals(AlertType.FULL_SCREEN, Members.capAlert(AlertType.ALARM, AlertType.FULL_SCREEN))
        assertEquals(AlertType.GENTLE, Members.capAlert(AlertType.GENTLE, AlertType.ALARM))
        assertEquals(AlertType.NORMAL, Members.capAlert(AlertType.AUTO, AlertType.ALARM))
        assertEquals(AlertType.GENTLE, Members.capAlert(AlertType.NORMAL, AlertType.GENTLE))
    }

    @Test
    fun names() {
        assertEquals("נועה", Members.shortName("נועה כהן"))
        assertEquals("מישהו", Members.shortName("  "))
        assertEquals("a@b.co", Members.emailKey(" A@B.co "))
        assertTrue(Members.looksLikeEmail("noa@gmail.com"))
        assertFalse(Members.looksLikeEmail("noa"))
    }
}
