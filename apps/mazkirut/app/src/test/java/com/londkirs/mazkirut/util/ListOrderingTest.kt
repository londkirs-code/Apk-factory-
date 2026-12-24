package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.local.DailyEntry
import com.londkirs.mazkirut.data.local.checklistCatalog
import com.londkirs.mazkirut.ui.screens.ListOrdering
import org.junit.Assert.assertEquals
import org.junit.Test

class ListOrderingTest {
    @Test fun editingAnOldItemChangesOrderButNotArchiveDate() {
        val first = DailyEntry(1, 10, 100, "ב", updatedAt = 500)
        val next = DailyEntry(2, 11, 200, "א")
        val rows = listOf(first, next)
        assertEquals(next, ListOrdering.NEW.daily(rows).first())
        assertEquals(first, ListOrdering.RECENT.daily(rows).first())
        assertEquals(next, ListOrdering.NAME.daily(rows).first())
        assertEquals(first, ListOrdering.REVERSE.daily(rows).first())
        val lists = checklistCatalog(emptyList(), emptyList(), rows)
        val recent = ListOrdering.RECENT.lists(lists).first()
        assertEquals("day/10", recent.key)
        assertEquals(100L, recent.createdAt)
        assertEquals(500L, recent.updatedAt)
    }
}
