package com.londkirs.mazkirut.data.model

import com.londkirs.mazkirut.util.CustomAlerts
import com.londkirs.mazkirut.util.Intensity

enum class ThemeMode { SYSTEM, LIGHT, DARK, SUNSET }

/** Color looks: one calm accent each. */
enum class Look(val label: String, val description: String) {
    CALM("שקט", "אפור ניטרלי וכחול־ירקרק"),
    STONE("אבן", "חם: חול, טרקוטה וזית"),
    SEA("ים", "קריר: תכלת, טורקיז וירוק"),
}

/** The small tiles on the home screen ("בית"), in the order they appear. [onByDefault] = shown on a new install. */
enum class HomeTile(val label: String, val onByDefault: Boolean = true) {
    PROGRESS("התקדמות היום"),
    HABITS("הרגלים"),
    SCHEDULE("סדר יום"),
    ADD("משימה חדשה", onByDefault = false),
    SHOPPING("קניות"),
    TASKS("כל המשימות"),
    DRAWER("מגירה"),
    TOGETHER("ביחד"),
    UNPACK("לפרוק / לבדיקה"),
    PROJECTS("פרויקטים"),
    WEEK("התקדמות שבועית", onByDefault = false),
    COACH("המאמן", onByDefault = false),
    SEARCH("חיפוש", onByDefault = false);

    companion object {
        val defaults: Set<String> get() = entries.filter { it.onByDefault }.map { it.name }.toSet()
    }
}

enum class UiScale(val factor: Float, val label: String) { NORMAL(1f, "רגיל"), SMALL(0.9f, "מוקטן"), SMALLER(0.8f, "מוקטן מאוד") }

/** Extra tools that can be turned on or off ("כלים נוספים"). */
enum class Tool(val label: String, val description: String) {
    HABITS("הרגלים", "דברים קטנים שחוזרים כל יום, עם רצף ועידוד"),
    PROJECTS("פרויקטים", "מטרות גדולות, צעד אחד בכל פעם"),
    SCHEDULE("סדר יום", "מבנה ליום ושיבוץ משימות בזמן הפנוי"),
    RITUALS("טקסי בוקר וערב", "דקה של סידור היום, בשקט"),
    PROGRESS("התקדמות וסיכום שבועי", "מה הצלחת השבוע"),
    QUIET("מסגרות שקט", "זמן מוגן בלי הפרעות, כשאתה מתכנן אותו"),
    ZMANIM("זמני היום", "שקיעה, הדלקת נרות וזמני תפילה"),
}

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
    /** Quiet set from the home-screen widget, until this moment (epoch millis). */
    val quietUntil: Long = 0L,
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
    /** App lock: salted hash of the code (null = no lock) and when to lock again after leaving. */
    val lockHash: String? = null,
    val lockSalt: String? = null,
    val lockAfterMin: Int = 0,
    /** A planned quiet frame ("מסגרת שקט"): no sound between start and end. 0 = none. */
    val frameTitle: String = "",
    val frameStart: Long = 0L,
    val frameEnd: Long = 0L,
    /** How many reminders waited for the end of the frame. */
    val frameDeferred: Int = 0,
    val onboarded: Boolean = false,
    val tools: Set<String> = Tool.entries.map { it.name }.toSet(),
    val look: Look = Look.CALM,
    /** Names and words that often come up, comma separated; helps speech and understanding. */
    val personalWords: String = "",
    val uiScale: UiScale = UiScale.NORMAL,
    /** "משפטי עידוד": a line on "היום" and a warm word when a task is done. */
    val encouragement: Boolean = true,
    /** "כרטיס מיקוד": after [focusMinutes] in one of [focusApps] (package names), a gentle card. */
    val focusCard: Boolean = false,
    val focusApps: Set<String> = emptySet(),
    val focusMinutes: Int = 20,
    /** "עוד רבע שעה" until this moment (epoch millis). */
    val focusSnoozedUntil: Long = 0L,
    /** Start of the app session the card was already shown for (-1 = none). */
    val focusShownFor: Long = -1L,
    /** "המקבל שולט": the loudest a task or nudge from someone else may be here. */
    val incomingMax: AlertType = AlertType.FULL_SCREEN,
    /** Which HomeTile names show on the home screen. */
    val showDailyOnHome: Boolean = true,
    val homeTiles: Set<String> = HomeTile.defaults,
) {
    fun has(tool: Tool) = tool.name in tools
    fun inFrame(now: Long = System.currentTimeMillis()) = frameEnd > now && frameStart <= now
}
