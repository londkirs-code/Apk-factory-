package com.londkirs.mazkirut.data.local

import android.content.Context
import android.content.SharedPreferences
import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.AppSettings
import com.londkirs.mazkirut.data.model.SoundStyle
import com.londkirs.mazkirut.data.model.ThemeMode
import com.londkirs.mazkirut.data.model.VibrationStyle
import com.londkirs.mazkirut.util.CustomAlerts
import com.londkirs.mazkirut.util.Intensity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())
    val flow: StateFlow<AppSettings> = state.asStateFlow()
    val value: AppSettings get() = state.value

    private inline fun <reified E : Enum<E>> SharedPreferences.enum(key: String, default: E): E =
        getString(key, null)?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default

    private fun SharedPreferences.intOrNull(key: String): Int? = if (contains(key)) getInt(key, 0) else null

    private fun read(): AppSettings {
        val d = AppSettings()
        return with(prefs) {
            AppSettings(
                themeMode = enum("theme", d.themeMode),
                defaultAlertType = enum("alert", d.defaultAlertType),
                defaultRemindBeforeMin = getInt("before", d.defaultRemindBeforeMin),
                intensity = enum("intensity", d.intensity),
                custom = CustomAlerts(
                    regular = enum("customRegular", d.custom.regular),
                    important = enum("customImportant", d.custom.important),
                    urgent = enum("customUrgent", d.custom.urgent),
                    loudFrom = intOrNull("loudFrom"),
                    loudTo = intOrNull("loudTo"),
                ),
                followUpMinutes = getInt("followUp", d.followUpMinutes),
                repeatMinutes = getInt("repeatMinutes", d.repeatMinutes),
                maxRepeats = getInt("maxRepeats", d.maxRepeats),
                quietEnabled = getBoolean("quietOn", d.quietEnabled),
                quietStart = getInt("quietStart", d.quietStart),
                quietEnd = getInt("quietEnd", d.quietEnd),
                dayEndsHour = getInt("dayEnds", d.dayEndsHour),
                soundStyle = enum("sound", d.soundStyle),
                customSoundUri = getString("soundUri", null),
                customSoundName = getString("soundName", null),
                vibration = enum("vibration", d.vibration),
                alarmVolume = getFloat("volume", d.alarmVolume),
                ringOnSilent = getBoolean("ringOnSilent", d.ringOnSilent),
                flashOnSilent = getBoolean("flashOnSilent", d.flashOnSilent),
                torchFlash = getBoolean("torch", d.torchFlash),
                hebrewDates = getBoolean("hebrewDates", d.hebrewDates),
                placeName = getString("place", d.placeName) ?: d.placeName,
                tasksGrid = getBoolean("grid", d.tasksGrid),
                ritualMorning = if (contains("ritualMorning")) intOrNull("ritualMorning")?.takeIf { it >= 0 } else d.ritualMorning,
                ritualNoon = if (contains("ritualNoon")) intOrNull("ritualNoon")?.takeIf { it >= 0 } else d.ritualNoon,
                ritualEvening = if (contains("ritualEvening")) intOrNull("ritualEvening")?.takeIf { it >= 0 } else d.ritualEvening,
                weeklySummary = getBoolean("weekly", d.weeklySummary),
                focusUntil = getLong("focusUntil", 0L),
                quietUntil = getLong("quietUntil", 0L),
                callCard = getBoolean("callCard", false),
                encouragement = getBoolean("encouragement", d.encouragement),
                focusCard = getBoolean("focusCard", false),
                focusApps = getStringSet("focusApps", emptySet())?.toSet() ?: emptySet(),
                focusMinutes = getInt("focusMinutes", d.focusMinutes),
                focusSnoozedUntil = getLong("focusSnoozedUntil", 0L),
                focusShownFor = getLong("focusShownFor", -1L),
                incomingMax = enum("incomingMax", d.incomingMax),
                showDailyOnHome = getBoolean("showDailyOnHome", d.showDailyOnHome),
                homeTiles = getStringSet("homeTiles", null)?.toSet() ?: d.homeTiles,
                shabbatQuiet = getBoolean("shabbat", d.shabbatQuiet),
                abroad = getBoolean("abroad", false),
                zmanAlerts = getStringSet("zmanAlerts", emptySet())?.toSet() ?: emptySet(),
                zmanLead = getInt("zmanLead", d.zmanLead),
                meatUntil = getLong("meatUntil", 0L),
                meatHours = getFloat("meatHours", d.meatHours),
                lockHash = getString("lockHash", null),
                lockSalt = getString("lockSalt", null),
                lockAfterMin = getInt("lockAfter", 0),
                frameTitle = getString("frameTitle", "") ?: "",
                frameStart = getLong("frameStart", 0L),
                frameEnd = getLong("frameEnd", 0L),
                frameDeferred = getInt("frameDeferred", 0),
                onboarded = getBoolean("onboarded", false),
                tools = getStringSet("tools", null)?.toSet() ?: d.tools,
                look = enum("look", d.look),
                personalWords = getString("personalWords", "") ?: "",
                uiScale = enum("uiScale", d.uiScale),
            )
        }
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val n = transform(state.value)
        prefs.edit().apply {
            putString("theme", n.themeMode.name)
            putString("alert", n.defaultAlertType.name)
            putInt("before", n.defaultRemindBeforeMin)
            putString("intensity", n.intensity.name)
            putString("customRegular", n.custom.regular.name)
            putString("customImportant", n.custom.important.name)
            putString("customUrgent", n.custom.urgent.name)
            n.custom.loudFrom?.let { putInt("loudFrom", it) } ?: remove("loudFrom")
            n.custom.loudTo?.let { putInt("loudTo", it) } ?: remove("loudTo")
            putInt("followUp", n.followUpMinutes)
            putInt("repeatMinutes", n.repeatMinutes)
            putInt("maxRepeats", n.maxRepeats)
            putBoolean("quietOn", n.quietEnabled)
            putInt("quietStart", n.quietStart)
            putInt("quietEnd", n.quietEnd)
            putInt("dayEnds", n.dayEndsHour)
            putString("sound", n.soundStyle.name)
            putString("soundUri", n.customSoundUri)
            putString("soundName", n.customSoundName)
            putString("vibration", n.vibration.name)
            putFloat("volume", n.alarmVolume)
            putBoolean("ringOnSilent", n.ringOnSilent)
            putBoolean("flashOnSilent", n.flashOnSilent)
            putBoolean("torch", n.torchFlash)
            putBoolean("hebrewDates", n.hebrewDates)
            putString("place", n.placeName)
            putBoolean("grid", n.tasksGrid)
            putInt("ritualMorning", n.ritualMorning ?: -1)
            putInt("ritualNoon", n.ritualNoon ?: -1)
            putInt("ritualEvening", n.ritualEvening ?: -1)
            putBoolean("weekly", n.weeklySummary)
            putLong("focusUntil", n.focusUntil)
            putLong("quietUntil", n.quietUntil)
            putBoolean("callCard", n.callCard)
            putBoolean("encouragement", n.encouragement)
            putBoolean("focusCard", n.focusCard)
            putStringSet("focusApps", n.focusApps)
            putInt("focusMinutes", n.focusMinutes)
            putLong("focusSnoozedUntil", n.focusSnoozedUntil)
            putLong("focusShownFor", n.focusShownFor)
            putString("incomingMax", n.incomingMax.name)
            putBoolean("showDailyOnHome", n.showDailyOnHome)
            putStringSet("homeTiles", n.homeTiles)
            putBoolean("shabbat", n.shabbatQuiet)
            putBoolean("abroad", n.abroad)
            putStringSet("zmanAlerts", n.zmanAlerts)
            putInt("zmanLead", n.zmanLead)
            putLong("meatUntil", n.meatUntil)
            putFloat("meatHours", n.meatHours)
            putString("lockHash", n.lockHash)
            putString("lockSalt", n.lockSalt)
            putInt("lockAfter", n.lockAfterMin)
            putString("frameTitle", n.frameTitle)
            putLong("frameStart", n.frameStart)
            putLong("frameEnd", n.frameEnd)
            putInt("frameDeferred", n.frameDeferred)
            putBoolean("onboarded", n.onboarded)
            putStringSet("tools", n.tools)
            putString("look", n.look.name)
            putString("personalWords", n.personalWords)
            putString("uiScale", n.uiScale.name)
        }.apply()
        state.value = n
    }
}
