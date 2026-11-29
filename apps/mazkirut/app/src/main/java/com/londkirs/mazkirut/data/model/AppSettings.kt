package com.londkirs.mazkirut.data.model

import com.londkirs.mazkirut.util.CustomAlerts
import com.londkirs.mazkirut.util.Intensity

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** The sound of loud reminders. Tones are synthesized by the app itself (no audio files). */
enum class SoundStyle(val label: String, val description: String) {
    PHONE("השעון של הטלפון", "צליל השעון המעורר שמוגדר בטלפון"),
    CHIMES("פעמונים", "שלושה צלילים עולים, רכים"),
    MARIMBA("מרימבה", "צליל עץ קצר וחמים"),
    GLOW("זוהר", "אקורד ארוך שמתעצם לאט"),
    BIRDS("ציוץ", "צלילים גבוהים וקלים, כמו בוקר"),
    CUSTOM("צליל שבחרתי", "צליל מהטלפון"),
}

enum class VibrationStyle(val label: String, val pattern: LongArray?) {
    WAVE("גל", longArrayOf(0, 900, 500)),
    TAPS("נקישות", longArrayOf(0, 120, 120, 120, 120, 120, 800)),
    KNOCK("דפיקה", longArrayOf(0, 200, 150, 400, 1000)),
    NONE("בלי רטט", null),
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultAlertType: AlertType = AlertType.AUTO,
    val defaultRemindBeforeMin: Int = 0,
    val intensity: Intensity = Intensity.MEDIUM,
    val custom: CustomAlerts = CustomAlerts(),
    /** "ביצעת כבר?" this many minutes after the reminder; 0 = never. */
    val followUpMinutes: Int = 60,
    /** Loud reminders that get no answer ring again every this many minutes. */
    val repeatMinutes: Int = 5,
    /** How many extra rings; 0 = until answered. */
    val maxRepeats: Int = 3,
    val quietEnabled: Boolean = false,
    val quietStart: Int = 22 * 60,
    val quietEnd: Int = 7 * 60,
    /** Until this hour after midnight it is still "today". */
    val dayEndsHour: Int = 0,
    val soundStyle: SoundStyle = SoundStyle.PHONE,
    val customSoundUri: String? = null,
    val customSoundName: String? = null,
    val vibration: VibrationStyle = VibrationStyle.WAVE,
    /** Volume of the alarm stream while ringing, 0..1. */
    val alarmVolume: Float = 0.8f,
    val ringOnSilent: Boolean = true,
    val flashOnSilent: Boolean = true,
    val torchFlash: Boolean = false,
    /** Show the Hebrew date at the top of "היום" and next to far dates. */
    val hebrewDates: Boolean = true,
    /** City for sunset and the times of the day (a name from Places). */
    val placeName: String = "ירושלים",
    /** Lists shown as tiles instead of rows. */
    val tasksGrid: Boolean = false,
    /** Short daily check-ins ("טקסים"); minute of the day, null = off. */
    val ritualMorning: Int? = 8 * 60,
    val ritualNoon: Int? = null,
    val ritualEvening: Int? = 21 * 60,
    /** Friday summary of the week. */
    val weeklySummary: Boolean = true,
    /** "אווירת עבודה": the app stays quiet until this moment (epoch millis). */
    val focusUntil: Long = 0L,
    /** Pop the drawer note of the person on the phone. */
    val callCard: Boolean = false,
    /** Full quiet from candle lighting until Shabbat / holiday ends; reminders wait until after. */
    val shabbatQuiet: Boolean = true,
    /** Outside Israel: second holiday days. */
    val abroad: Boolean = false,
    /** Times of the day to be reminded of (Zman names) and how long before. */
    val zmanAlerts: Set<String> = emptySet(),
    val zmanLead: Int = 15,
    /** "אני בשרי": dairy allowed from this moment (epoch millis); 0 = not counting. */
    val meatUntil: Long = 0L,
    val meatHours: Float = 6f,
)
