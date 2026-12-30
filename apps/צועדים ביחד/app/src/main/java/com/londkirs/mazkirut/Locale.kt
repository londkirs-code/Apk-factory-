package com.londkirs.mazkirut

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** The app is Hebrew-only: force Hebrew (and with it right-to-left layout) whatever the phone language. */
val HEBREW: Locale = Locale.forLanguageTag("he")

fun Context.withHebrew(): Context {
    Locale.setDefault(HEBREW)
    val config = Configuration(resources.configuration)
    config.setLocale(HEBREW)
    config.setLayoutDirection(HEBREW)
    return createConfigurationContext(config)
}
