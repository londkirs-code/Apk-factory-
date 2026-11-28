package com.londkirs.barcodia.data

import android.content.Context
import com.londkirs.barcodia.model.BarcodeType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) { SYSTEM("לפי המערכת"), LIGHT("בהיר"), DARK("כהה") }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val vibrate: Boolean = true,
    val beep: Boolean = false,
    val autoCopy: Boolean = false,
    val saveHistory: Boolean = true,
    val keepScreenOn: Boolean = true,
    val tryHarder: Boolean = true,
    val continuousDefault: Boolean = false,
    val confirmLinks: Boolean = true,
    val enabledFormats: Set<BarcodeType> = BarcodeType.entries.toSet(),
    val onboardingDone: Boolean = false,
    val largeControls: Boolean = false,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        val d = AppSettings()
        val formats = prefs.getStringSet("formats", null)
            ?.mapNotNull { BarcodeType.byName(it) }?.toSet()
            ?.takeIf { it.isNotEmpty() } ?: d.enabledFormats
        return AppSettings(
            themeMode = runCatching { ThemeMode.valueOf(prefs.getString("theme", d.themeMode.name)!!) }.getOrDefault(d.themeMode),
            dynamicColor = prefs.getBoolean("dynamic", d.dynamicColor),
            vibrate = prefs.getBoolean("vibrate", d.vibrate),
            beep = prefs.getBoolean("beep", d.beep),
            autoCopy = prefs.getBoolean("autoCopy", d.autoCopy),
            saveHistory = prefs.getBoolean("saveHistory", d.saveHistory),
            keepScreenOn = prefs.getBoolean("keepScreenOn", d.keepScreenOn),
            tryHarder = prefs.getBoolean("tryHarder", d.tryHarder),
            continuousDefault = prefs.getBoolean("continuous", d.continuousDefault),
            confirmLinks = prefs.getBoolean("confirmLinks", d.confirmLinks),
            enabledFormats = formats,
            onboardingDone = prefs.getBoolean("onboardingDone", d.onboardingDone),
            largeControls = prefs.getBoolean("largeControls", d.largeControls),
        )
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val s = transform(_settings.value)
        _settings.value = s
        prefs.edit()
            .putString("theme", s.themeMode.name)
            .putBoolean("dynamic", s.dynamicColor)
            .putBoolean("vibrate", s.vibrate)
            .putBoolean("beep", s.beep)
            .putBoolean("autoCopy", s.autoCopy)
            .putBoolean("saveHistory", s.saveHistory)
            .putBoolean("keepScreenOn", s.keepScreenOn)
            .putBoolean("tryHarder", s.tryHarder)
            .putBoolean("continuous", s.continuousDefault)
            .putBoolean("confirmLinks", s.confirmLinks)
            .putStringSet("formats", s.enabledFormats.map { it.name }.toSet())
            .putBoolean("onboardingDone", s.onboardingDone)
            .putBoolean("largeControls", s.largeControls)
            .apply()
    }
}
