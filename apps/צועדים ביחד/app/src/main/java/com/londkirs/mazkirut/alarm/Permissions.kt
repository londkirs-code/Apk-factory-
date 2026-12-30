package com.londkirs.mazkirut.alarm

import com.londkirs.mazkirut.data.model.AlertType
import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat

/** Device permissions the reminders depend on. Each is requested only when it is actually needed. */
enum class Need { NOTIFICATIONS, EXACT_ALARMS, FULL_SCREEN, OVERLAY, BATTERY }

object Permissions {
    fun notificationsAllowed(context: Context): Boolean {
        val runtime = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return runtime && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun exactAlarmsAllowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    fun fullScreenAllowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < 34 || context.getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    /**
     * "הצגה מעל אפליקציות אחרות". With it, the app may open its own screen from the background
     * (Android 10+ allows that only to apps that hold it): the full-screen reminder, the alarm, the habit card
     * and the focus card then open for real even when the phone is in use, and not only as a banner.
     */
    fun overlayAllowed(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun batteryUnrestricted(context: Context): Boolean =
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)

    fun isGranted(context: Context, need: Need): Boolean = when (need) {
        Need.NOTIFICATIONS -> notificationsAllowed(context)
        Need.EXACT_ALARMS -> exactAlarmsAllowed(context)
        Need.FULL_SCREEN -> fullScreenAllowed(context)
        Need.OVERLAY -> overlayAllowed(context)
        Need.BATTERY -> batteryUnrestricted(context)
    }

    /** Whether this permission exists on this Android version at all. */
    fun applies(need: Need): Boolean = when (need) {
        Need.NOTIFICATIONS, Need.BATTERY, Need.OVERLAY -> true
        // From Android 13 the app holds USE_EXACT_ALARM, which needs no approval.
        Need.EXACT_ALARMS -> Build.VERSION.SDK_INT in 31..32
        Need.FULL_SCREEN -> Build.VERSION.SDK_INT >= 34
    }

    /** What a reminder of this type needs and is still missing. */
    fun missingFor(context: Context, type: AlertType): List<Need> {
        val needs = mutableListOf(Need.NOTIFICATIONS, Need.EXACT_ALARMS)
        // AUTO may turn into full screen for important tasks.
        if (type == AlertType.FULL_SCREEN || type == AlertType.ALARM || type == AlertType.AUTO) {
            needs += Need.FULL_SCREEN
            needs += Need.OVERLAY
        }
        return needs.filter { applies(it) && !isGranted(context, it) }
    }

    /** Settings screen for a permission that cannot be requested with a runtime dialog. */
    fun settingsIntent(context: Context, need: Need): Intent {
        val pkg = Uri.parse("package:" + context.packageName)
        return when (need) {
            Need.NOTIFICATIONS -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            Need.EXACT_ALARMS -> if (Build.VERSION.SDK_INT >= 31)
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg)
            else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
            Need.FULL_SCREEN -> if (Build.VERSION.SDK_INT >= 34)
                Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg)
            else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
            Need.OVERLAY -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg)
            Need.BATTERY -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

/**
 * Opens one of the app's own screens over whatever is on the phone, when "הצגה מעל אפליקציות" is given.
 * Without it Android ignores the request while the phone is in use, and the notification stays a banner.
 */
fun Context.openOverApps(intent: Intent): Boolean {
    if (!Permissions.overlayAllowed(this)) return false
    return try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: Exception) {
        android.util.Log.w("Permissions", "Could not open over other apps", e)
        false
    }
}
