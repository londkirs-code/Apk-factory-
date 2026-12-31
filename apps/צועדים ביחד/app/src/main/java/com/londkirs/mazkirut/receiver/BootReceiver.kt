package com.londkirs.mazkirut.receiver

import com.londkirs.mazkirut.app
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Alarms are cleared on reboot and app update; register them again. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,\n            Intent.ACTION_TIME_CHANGED,\n            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED" -> Unit
            else -> return
        }
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                com.londkirs.mazkirut.alarm.UserAlarmScheduler(context).scheduleAll()
                context.app.repository.rescheduleAll()
                context.app.goals.rescheduleAll()
                com.londkirs.mazkirut.alarm.RitualScheduler(context).scheduleAll(context.app.settings.value)
                ZmanReceiver.schedule(context, context.app.settings.value)
                FocusCardReceiver.sync(context, context.app.settings.value.focusCard)
            } finally {
                pending.finish()
            }
        }
    }
}
