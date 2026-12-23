package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.local.*
import org.junit.Assert.*
import org.junit.Test

class ArchiveOrganizerTest {
    private fun list(key: String, title: String, item: String) =
        SavedChecklist(key, title, listOf(ChecklistItem(1, item, false)))

    @Test fun groupsByContentAndKeepsManualFolders() {
        val a = list("list/1", "ראשון", "מעבדה")
        val b = list("list/2", "שני", "מעבדה")
        val c = list("list/3", "קניות", "חלב")
        val results = suggestFolders(listOf(a,b,c), mapOf(c.key to "אישי"), listOf("אישי"))
        assertEquals(mapOf(a.key to "מעבדה", b.key to "מעבדה"), results)
    }
    @Test fun usesUserFolderAndArchivesAtTheWeekBoundary() {
        val trip = list("list/1", "חיפה מחר", "רכבת")
        val day = list("day/2", "תאריך עברי", "לחם").copy(firstEntry = 1000L)
        val result = suggestFolders(listOf(trip, day), emptyMap(), listOf("חיפה"))
        assertEquals("חיפה", result[trip.key])
        assertEquals("קניות", result[day.key])
        assertFalse(day.expired(604800999L))
        assertTrue(day.expired(604801000L))
    }
}
