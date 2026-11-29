package com.londkirs.mazkirut.data.local

import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.AppSettings
import com.londkirs.mazkirut.data.model.ThemeMode
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())
    val flow: StateFlow<AppSettings> = state.asStateFlow()

    private fun read() = AppSettings(
        themeMode = ThemeMode.entries.firstOrNull { it.name == prefs.getString("theme", null) } ?: ThemeMode.SYSTEM,
        defaultAlertType = AlertType.from(prefs.getString("alert", null)),
        defaultRemindBeforeMin = prefs.getInt("before", 0),
    )

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(state.value)
        prefs.edit()
            .putString("theme", next.themeMode.name)
            .putString("alert", next.defaultAlertType.name)
            .putInt("before", next.defaultRemindBeforeMin)
            .apply()
        state.value = next
    }
}
