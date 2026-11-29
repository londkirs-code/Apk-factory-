package com.londkirs.mazkirut.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.londkirs.mazkirut.data.model.AppSettings
import com.londkirs.mazkirut.receiver.RitualReceiver
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Short daily check-ins ("טקסים") and the Friday summary. */
enum class Ritual { MORNING, NOON, EVENING, WEEKLY }

class RitualScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun minuteOf(r: Ritual, s: AppSettings): Int? = when (r) {
        Ritual.MORNING -> s.ritualMorning
        Ritual.NOON -> s.ritualNoon
        Ritual.EVENING -> s.ritualEvening
        Ritual.WEEKLY -> if (s.weeklySummary) 12 * 60 else null
    }

    fun scheduleAll(s: AppSettings) = Ritual.entries.forEach { schedule(it, s) }

    fun schedule(r: Ritual, s: AppSettings) {
        val op = pending(r)
        alarmManager.cancel(op)
        val minute = minuteOf(r, s) ?: return
        val now = LocalDateTime.now()
        var day = LocalDate.now()
        repeat(8) {
            val at = day.atTime(LocalTime.of(minute / 60, minute % 60))
            val ok = at.isAfter(now) && (r != Ritual.WEEKLY || day.dayOfWeek == DayOfWeek.FRIDAY) &&
                (r == Ritual.WEEKLY || day.dayOfWeek != DayOfWeek.SATURDAY)
            if (ok) {
                val trigger = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, op)
                return
            }
            day = day.plusDays(1)
        }
    }

    private fun pending(r: Ritual): PendingIntent = PendingIntent.getBroadcast(
        context, 2_000_000 + r.ordinal,
        Intent(context, RitualReceiver::class.java).setAction(RitualReceiver.ACTION).putExtra(RitualReceiver.EXTRA, r.name),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
