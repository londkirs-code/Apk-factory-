package com.londkirs.mazkirut.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.londkirs.mazkirut.receiver.UserAlarmReceiver
import com.londkirs.mazkirut.ui.MainActivity
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class UserAlarm(
    val id: Long,
    val hour: Int,
    val minute: Int,
    val label: String,
    val days: Set<Int>,
    val enabled: Boolean,
)

object UserAlarmStore {
    private const val PREFS = "user_system_alarms"
    private const val KEY = "items"

    fun all(context: Context): List<UserAlarm> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                val days = o.optJSONArray("days") ?: JSONArray()
                UserAlarm(
                    o.getLong("id"), o.getInt("hour"), o.getInt("minute"),
                    o.optString("label"), (0 until days.length()).map { days.getInt(it) }.toSet(),
                    o.optBoolean("enabled", true),
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    fun save(context: Context, alarms: List<UserAlarm>) {
        val array = JSONArray()
        alarms.forEach { alarm ->
            val days = JSONArray()
            alarm.days.sorted().forEach { day -> days.put(day) }
            array.put(JSONObject().put("id", alarm.id).put("hour", alarm.hour).put("minute", alarm.minute)
                .put("label", alarm.label).put("days", days).put("enabled", alarm.enabled))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, array.toString()).apply()
        UserAlarmScheduler(context).scheduleAll(alarms)
    }
}

class UserAlarmScheduler(private val context: Context) {
    private val manager = context.getSystemService(AlarmManager::class.java)

    fun scheduleAll(alarms: List<UserAlarm> = UserAlarmStore.all(context)) {
        alarms.forEach { alarm ->
            cancel(alarm.id)
            if (alarm.enabled) nextTime(alarm)?.let { at ->
                val show = PendingIntent.getActivity(
                    context, (alarm.id xor 0x5A5A).toInt(),
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                val operation = PendingIntent.getBroadcast(
                    context, alarm.id.toInt(), Intent(context, UserAlarmReceiver::class.java)
                        .setAction(UserAlarmReceiver.ACTION_FIRE).putExtra(UserAlarmReceiver.EXTRA_ID, alarm.id),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                try {
                    manager.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), operation)
                } catch (_: SecurityException) {
                    manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
                }
            }
        }
    }

    fun cancel(id: Long) {
        val operation = PendingIntent.getBroadcast(
            context, id.toInt(), Intent(context, UserAlarmReceiver::class.java).setAction(UserAlarmReceiver.ACTION_FIRE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.cancel(operation)
        operation.cancel()
    }

    private fun nextTime(alarm: UserAlarm): Long? {
        val now = Calendar.getInstance()
        val candidate = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (alarm.days.isEmpty()) {
            if (!candidate.after(now)) candidate.add(Calendar.DAY_OF_YEAR, 1)
            return candidate.timeInMillis
        }
        for (offset in 0..7) {
            val day = Calendar.getInstance().apply {
                timeInMillis = now.timeInMillis
                add(Calendar.DAY_OF_YEAR, offset)
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (day.get(Calendar.DAY_OF_WEEK) in alarm.days && day.after(now)) return day.timeInMillis
        }
        return null
    }
}
