package com.londkirs.mazkirut.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.receiver.HabitReceiver
import java.time.LocalDateTime
import java.time.ZoneId

/** One alarm per habit: its next reminder. */
class HabitScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(habit: Habit, at: LocalDateTime?) {
        cancel(habit.id)
        at ?: return
        val trigger = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        setAt(trigger, pending(habit.id, HabitReceiver.ACTION_REMIND))
    }

    /** "עוד 10 דקות" on a habit. */
    fun later(habitId: Long, minutes: Int) {
        setAt(System.currentTimeMillis() + minutes * 60_000L, pending(habitId, HabitReceiver.ACTION_REMIND))
    }

    fun cancel(habitId: Long) = alarmManager.cancel(pending(habitId, HabitReceiver.ACTION_REMIND))

    private fun setAt(trigger: Long, op: PendingIntent) {
        try {
            if (Permissions.exactAlarmsAllowed(context)) alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, op)
            else alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, op)
        } catch (e: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, op)
        }
    }

    fun pending(habitId: Long, action: String): PendingIntent =
        PendingIntent.getBroadcast(
            context, (habitId * 4 + HabitReceiver.slot(action)).toInt(),
            Intent(context, HabitReceiver::class.java).setAction(action).putExtra(HabitReceiver.EXTRA_HABIT, habitId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
}
