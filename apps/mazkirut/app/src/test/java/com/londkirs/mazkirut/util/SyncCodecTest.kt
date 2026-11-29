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

    private fun longs(m: Map<String, Any?>) = m.mapValues { (_, v) -> if (v is Int) v.toLong() else v }

    @Test
    fun habitDayIds() {
        assertEquals("abc:20000", SyncCodec.habitLogId("abc", 20000))
        assertEquals("abc" to 20000L, SyncCodec.parseHabitLogId("abc:20000"))
        assertNull(SyncCodec.parseHabitLogId("nocolon"))
        assertNull(SyncCodec.parseHabitLogId("abc:x"))
    }

    @Test
    fun everyKindRoundTrips() {
        val s = com.londkirs.mazkirut.data.model.Series(title = "תרופה", kind = "DAILY", times = "480,1200", startDay = 20000, skipShabbat = true, syncId = "s1", updatedAt = 9, createdAt = 1)
        assertEquals(s, SyncCodec.toSeries("s1", longs(SyncCodec.series(s, null)), null, null))
        val h = com.londkirs.mazkirut.data.model.Habit(title = "מים", emoji = "💧", timeMinutes = 600, alertType = "FULL_SCREEN", syncId = "h1", updatedAt = 3, createdAt = 2)
        assertEquals(h, SyncCodec.toHabit("h1", longs(SyncCodec.habit(h, null)), null, null))
        val tr = com.londkirs.mazkirut.data.model.Track(title = "כושר", why = "בריאות", syncId = "t1", updatedAt = 4, createdAt = 2)
        assertEquals(tr, SyncCodec.toTrack("t1", longs(SyncCodec.track(tr)), null))
        val p = com.londkirs.mazkirut.data.model.Project(title = "מעבר דירה", goal = "בדירה חדשה", targetDay = 20100, syncId = "p1", updatedAt = 5, createdAt = 2)
        assertEquals(p, SyncCodec.toProject("p1", longs(SyncCodec.project(p)), null))
        val b = com.londkirs.mazkirut.data.model.DayBlock(title = "עבודה", kind = "WORK", startMinute = 540, endMinute = 1020, daysMask = 31, syncId = "b1", updatedAt = 6)
        assertEquals(b, SyncCodec.toBlock("b1", longs(SyncCodec.block(b)), null))
        val d = com.londkirs.mazkirut.data.model.DrawerItem(section = "DEBT", text = "על הפיצה", person = "משה", amount = 50.5, syncId = "d1", updatedAt = 7, createdAt = 2)
        assertEquals(d, SyncCodec.toDrawer("d1", longs(SyncCodec.drawer(d)), null))
        val log = com.londkirs.mazkirut.data.model.HabitLog(habitId = 4, day = 20000, status = "SKIP", at = 8)
        assertEquals(log, SyncCodec.toHabitLog(4, 20000, longs(SyncCodec.habitLog(log))))
    }

    @Test
    fun taskLinksTravelAsSyncIds() {
        val t = Task(title = "שלב 2", projectId = 3, stepOrder = 2, seriesId = null, syncId = "x", updatedAt = 1)
        val m = SyncCodec.task(t, "L", SyncCodec.TaskLinks(list = "L", project = "P"))
        assertEquals("P", m["project"])
        assertEquals(2, m["stepOrder"])
        val back = SyncCodec.toTask("x", longs(m), null, listId = 1, seriesId = null, projectId = 77)
        assertEquals(77L, back.projectId)
        assertEquals(2, back.stepOrder)
    }
}
