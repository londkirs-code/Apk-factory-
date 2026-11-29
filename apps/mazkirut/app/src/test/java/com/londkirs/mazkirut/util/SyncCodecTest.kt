package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.sync.SyncCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncCodecTest {

    @Test
    fun roundTripKeepsWhatTheUserTyped() {
        val t = Task(id = 3, title = "לקנות חלב", note = "2 ליטר", priority = 1, dueDate = 20_000, dueTime = 600,
            reminderOn = true, alertType = "ALARM", quantity = "2", emoji = "🥛", syncId = "abc", updatedAt = 500, createdAt = 100)
        // Firestore gives numbers back as Long.
        val m = SyncCodec.task(t, "list1").mapValues { (_, v) -> if (v is Int) v.toLong() else v }
        val back = SyncCodec.toTask("abc", m, null, listId = 9)
        assertEquals(t.copy(id = 0, listId = 9), back)
        assertEquals("list1", m["list"])
    }

    @Test
    fun localOnlyFieldsSurviveARemoteChange() {
        val local = Task(id = 5, title = "old", seriesId = 2, projectId = 4, stepOrder = 1, imagePath = "/x.jpg", syncId = "s", updatedAt = 10)
        val remote = SyncCodec.task(local.copy(title = "new", updatedAt = 20), null)
        val merged = SyncCodec.toTask("s", remote, local, listId = null)
        assertEquals("new", merged.title)
        assertEquals(5L, merged.id)
        assertEquals(2L, merged.seriesId)
        assertEquals("/x.jpg", merged.imagePath)
        assertEquals(20L, merged.updatedAt)
    }

    @Test
    fun newerWins() {
        assertTrue(SyncCodec.isNewer(20, 10))
        assertFalse(SyncCodec.isNewer(10, 10))
        assertTrue(SyncCodec.isNewer(1, null))
    }

    @Test
    fun deletion() {
        val d = SyncCodec.deleted(77)
        assertTrue(SyncCodec.isDeleted(d))
        assertEquals(77L, SyncCodec.updatedAt(d))
        assertFalse(SyncCodec.isDeleted(SyncCodec.task(Task(title = "x"), null)))
        assertNull(SyncCodec.toTask("q", mapOf("title" to "t"), null, null).dueDate)
    }
}
