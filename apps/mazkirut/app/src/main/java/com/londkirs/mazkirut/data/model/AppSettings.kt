package com.londkirs.mazkirut.data.model

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultAlertType: AlertType = AlertType.NORMAL,
    val defaultRemindBeforeMin: Int = 0,
)
