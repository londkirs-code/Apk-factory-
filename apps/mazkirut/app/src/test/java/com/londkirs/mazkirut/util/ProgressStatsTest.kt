package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.EventType
import com.londkirs.mazkirut.data.model.TaskEvent
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ProgressStatsTest {
    private val zone = ZoneId.of("Asia/Jerusalem")
    private fun at(h: Int, m: Int = 0) = LocalDate.of(2026, 11, 20).atTime(h, m).atZone(zone).toInstant().toEpochMilli()
    private fun e(task: Long, type: EventType, ms: Long, detail: String = "") = TaskEvent(taskId = task, type = type.name, at = ms, detail = detail)

    @Test
    fun countsOnTimeSnoozesAndSilence() {
        val events = listOf(
            e(1, EventType.REMINDED, at(9)), e(1, EventType.DONE, at(9, 20)), // on time
            e(2, EventType.REMINDED, at(10)), e(2, EventType.SNOOZED, at(17)), e(2, EventType.SNOOZED, at(17, 30)),
            e(2, EventType.STUCK, at(18), "big"), e(2, EventType.DONE, at(19)),
            e(3, EventType.REMINDED, at(11)), // never answered
        )
        val r = ProgressStats.of(events, zone)
        assertEquals(3, r.reminded)
        assertEquals(1, r.doneOnTime)
        assertEquals(2, r.snoozes)
        assertEquals(1, r.noAnswer)
        assertEquals(17, r.snoozeHour)
        assertEquals(mapOf("big" to 1), r.stuckReasons)
        assertEquals(listOf(2L to 2), r.mostSnoozed)
        assertEquals(540, r.typicalMinutesToDone) // median of 20 and 540 -> index 1
    }
}
