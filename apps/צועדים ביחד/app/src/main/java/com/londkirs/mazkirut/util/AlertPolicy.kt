package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.Priority

/** How much the app steps into the day. */
enum class Intensity { WEAK, MEDIUM, STRONG, CUSTOM }

/** The user's own choice per importance, used with [Intensity.CUSTOM]. */
data class CustomAlerts(
    val regular: AlertType = AlertType.NORMAL,
    val important: AlertType = AlertType.FULL_SCREEN,
    val urgent: AlertType = AlertType.ALARM,
    /** Full screen / alarm only between these minutes of the day; null = any time. */
    val loudFrom: Int? = null,
    val loudTo: Int? = null,
)

/**
 * Decides how a reminder actually alerts, from what the task asked for ("אוטומטי" or a
 * specific type), its importance, the chosen intensity and quiet hours. Pure Kotlin, unit-tested.
 */
object AlertPolicy {
    fun resolve(
        chosen: AlertType,
        priority: Int,
        intensity: Intensity,
        custom: CustomAlerts,
        minuteOfDay: Int,
        quietNow: Boolean,
    ): AlertType {
        if (quietNow) return AlertType.GENTLE
        if (chosen != AlertType.AUTO) return chosen
        if (priority <= Priority.LOW) return AlertType.GENTLE
        return when (intensity) {
            Intensity.WEAK -> if (priority >= Priority.URGENT) AlertType.FULL_SCREEN else AlertType.NORMAL
            Intensity.MEDIUM -> when {
                priority >= Priority.URGENT -> AlertType.ALARM
                priority >= Priority.IMPORTANT -> AlertType.FULL_SCREEN
                else -> AlertType.NORMAL
            }
            Intensity.STRONG -> if (priority >= Priority.IMPORTANT) AlertType.ALARM else AlertType.FULL_SCREEN
            Intensity.CUSTOM -> {
                val type = when {
                    priority >= Priority.URGENT -> custom.urgent
                    priority >= Priority.IMPORTANT -> custom.important
                    else -> custom.regular
                }
                val loud = type == AlertType.FULL_SCREEN || type == AlertType.ALARM
                val from = custom.loudFrom
                val to = custom.loudTo
                if (loud && from != null && to != null && !DayClock.inWindow(minuteOfDay, from, to)) AlertType.NORMAL else type
            }
        }
    }

    /** Loud reminders come back until answered. */
    fun repeatsUntilAnswered(type: AlertType): Boolean = type == AlertType.FULL_SCREEN || type == AlertType.ALARM

    /** How many times "ביצעת כבר?" is asked. */
    fun followUpTimes(intensity: Intensity): Int = if (intensity == Intensity.STRONG) Int.MAX_VALUE else 1
}
