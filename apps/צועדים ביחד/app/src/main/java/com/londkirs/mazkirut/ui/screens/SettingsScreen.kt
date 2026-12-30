package com.londkirs.mazkirut.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.material3.Button
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.londkirs.mazkirut.alarm.AlarmRinger
import com.londkirs.mazkirut.alarm.Need
import com.londkirs.mazkirut.alarm.Permissions
import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.AppSettings
import com.londkirs.mazkirut.data.model.SoundStyle
import com.londkirs.mazkirut.data.model.ThemeMode
import com.londkirs.mazkirut.data.model.VibrationStyle
import com.londkirs.mazkirut.ui.components.ChoiceField
import com.londkirs.mazkirut.ui.components.RadioRow
import com.londkirs.mazkirut.ui.components.SectionHeader
import com.londkirs.mazkirut.ui.components.TimePickDialog
import com.londkirs.mazkirut.ui.dialogs.needExplanation
import com.londkirs.mazkirut.ui.dialogs.needTitle
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.Intensity

private enum class Section(val title: String, val subtitle: String, val icon: ImageVector) {
    ACCOUNT("חשבון וסנכרון", "כניסה עם Google, אותן משימות בכל מכשיר, התראות מאחרים", Icons.Outlined.AccountCircle),
    TOOLS("כלים נוספים", "מה מופיע באפליקציה: הרגלים, פרויקטים, טקסים ועוד", Icons.Outlined.Extension),
    HOME("מסך הבית", "רשימת משימות יומיות ומשבצות הבית", Icons.Outlined.Home),
    LOOK("מראה ותאריך עברי", "בהיר או כהה, תאריך עברי, עיר", Icons.Outlined.Palette),
    INTENSITY("עוצמת המזכיר", "כמה המזכיר מתערב ביום שלך", Icons.Outlined.Tune),
    REMINDERS("תזכורות", "\"ביצעת כבר?\", צלצול חוזר, סוף היום", Icons.Outlined.Notifications),
    SOUND("צליל ורטט", "צליל, רטט, עוצמה, הבהוב", Icons.AutoMirrored.Outlined.VolumeUp),
    QUIET("שעות שקט", "שעות בלי צליל", Icons.Outlined.Bedtime),
    RITUALS("טקסים וסיכום שבועי", "דקה של סידור בבוקר, בצהריים ובערב", Icons.Outlined.WbTwilight),
    ZMANIM("זמני היום ושבת", "שקט בשבת ובחג, התראות לפני זמנים, \"אני בשרי\"", Icons.Outlined.WbSunny),
    SPEECH("Gemini ודיבור", "מפתח Gemini: דיבור, \"לפרוק\", המאמן ותכנון", Icons.Outlined.Mic),
    CALL("כרטיס בזמן שיחה", "\"הוא חייב לך 50\", \"להזכיר לו את הקובץ\"", Icons.Outlined.Call),
    FOCUS("כרטיס מיקוד", "\"זה המקום שבו רצית להיות?\" אחרי זמן ארוך באפליקציה", Icons.Outlined.CenterFocusStrong),
    DEVICE("הרשאות הטלפון", "מה מופעל ומה חסר", Icons.Outlined.PhoneAndroid),
    LOCK("נעילה בקוד", "קוד ספרות לפתיחת האפליקציה", Icons.Outlined.Lock),
    DATA("גיבוי ונתונים", "קובץ גיבוי, שחזור וניקוי", Icons.Outlined.DeleteSweep),
    LISTS("רשימות", "צ'קליסטים וקניות", Icons.AutoMirrored.Outlined.ListAlt),
    ABOUT("אודות", "גרסה ומה בקרוב", Icons.Outlined.Info),
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onManageLists: () -> Unit,
    onTestNotification: (AlertType) -> Unit,
    onFixPermission: (Need) -> Unit,
    contentPadding: PaddingValues,
    onCleanDone: () -> Unit = {},
    onDeleteAll: () -> Unit = {},
) {
    var open by rememberSaveable { mutableStateOf<Section?>(null) }
    BackHandler(enabled = open != null) { open = null }
    DisposableEffect(Unit) { onDispose { AlarmRinger.stopPreview() } }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding),
    ) {
        val section = open
        if (section == null) {
            Section.entries.forEach { s ->
                ListItem(
                    headlineContent = { Text(s.title, style = MaterialTheme.typography.titleMedium) },
                    supportingContent = { Text(s.subtitle) },
                    leadingContent = { Icon(s.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
                    modifier = Modifier
                        .heightIn(min = 64.dp)
                        .clickable { if (s == Section.LISTS) onManageLists() else open = s },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { open = null }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "חזרה להגדרות")
                }
                Text(section.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            }
            when (section) {
                Section.LOOK -> LookSection(settings, onUpdate)
                Section.HOME -> {
                    SwitchRow("הצגת רשימת משימות יומיות בתחתית מסך הבית", settings.showDailyOnHome) { show ->
                        onUpdate { it.copy(showDailyOnHome = show) }
                    }
                    HorizontalDivider()
                    Hint("המשבצות הקטנות בבית, שלוש בשורה. כל אחת מראה מה מחכה שם, ולחיצה פותחת אותה.")
                    com.londkirs.mazkirut.data.model.HomeTile.entries.forEach { t ->
                        SwitchRow(t.label, t.name in settings.homeTiles) { on ->
                            onUpdate { it.copy(homeTiles = if (on) it.homeTiles + t.name else it.homeTiles - t.name) }
                        }
                    }
                    Hint("הרגלים, סדר יום, פרויקטים והתקדמות מופיעים רק כשהכלי שלהם דלוק (הגדרות ← כלים נוספים).")
                    TextButton(
                        onClick = { onUpdate { it.copy(showDailyOnHome = true, homeTiles = com.londkirs.mazkirut.data.model.HomeTile.defaults) } },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("לחזור לברירת המחדל") }
                }
                Section.TOOLS -> {
                    Hint("במסך הראשי מופיעים היום, משימות, מגירה. מה שכבוי לא מופיע ולא מזכיר.")
                    com.londkirs.mazkirut.data.model.Tool.entries.forEach { t ->
                        SwitchRow(t.label, t.name in settings.tools) { on -> onUpdate { it.copy(tools = if (on) it.tools + t.name else it.tools - t.name) } }
                        Hint(t.description)
                    }
                }
                Section.INTENSITY -> IntensitySection(settings, onUpdate)
                Section.REMINDERS -> RemindersSection(settings, onUpdate, onTestNotification)
                Section.SOUND -> SoundSection(settings, onUpdate)
                Section.QUIET -> QuietSection(settings, onUpdate)
                Section.RITUALS -> RitualsSection(settings, onUpdate)
                Section.CALL -> CallSection(settings, onUpdate)
                Section.FOCUS -> FocusSection(settings, onUpdate)
                Section.ACCOUNT -> AccountSection(settings, onUpdate)
                Section.SPEECH -> com.londkirs.mazkirut.ui.components.SpeechSetup(settings, onUpdate)
                Section.ZMANIM -> ZmanimSection(settings, onUpdate)
                Section.LOCK -> LockSection(settings, onUpdate)
                Section.DATA -> DataSection(onCleanDone, onDeleteAll)
                Section.DEVICE -> DeviceSection(onFixPermission)
                Section.ABOUT -> AboutSection { onUpdate { it.copy(onboarded = false) } }
                Section.LISTS -> Unit
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun ColumnScope.LookSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    Column(Modifier.selectableGroup()) {
        ThemeMode.entries.forEach { mode ->
            RadioRow(
                label = when (mode) { ThemeMode.SYSTEM -> "לפי הטלפון"; ThemeMode.LIGHT -> "בהיר"; ThemeMode.DARK -> "כהה"; ThemeMode.SUNSET -> "לפי השקיעה (צבעי יום עד השקיעה)" },
                selected = settings.themeMode == mode,
                onClick = { onUpdate { it.copy(themeMode = mode) } },
            )
        }
    }
    SectionHeader("ערכת צבעים")
    Column(Modifier.selectableGroup()) {
        com.londkirs.mazkirut.data.model.Look.entries.forEach { look ->
            RadioRow(look.label, settings.look == look, { onUpdate { it.copy(look = look) } }, detail = look.description)
        }
    }
    SectionHeader("גודל")
    Column(Modifier.selectableGroup()) {
        com.londkirs.mazkirut.data.model.UiScale.entries.forEach { sc ->
            RadioRow(sc.label, settings.uiScale == sc, { onUpdate { it.copy(uiScale = sc) } })
        }
    }
    Hint("מקטין את כל האפליקציה באותו יחס. גודל הטקסט עצמו נקבע לפי הגדרת הגופן בטלפון.")
    SwitchRow("רשימות בתצוגת ריבועים", settings.tasksGrid) { on -> onUpdate { it.copy(tasksGrid = on) } }
    SwitchRow("משפטי עידוד", settings.encouragement) { on -> onUpdate { it.copy(encouragement = on) } }
    Hint("משפט קצר בראש מסך הבית, ומילה טובה כשמסמנים משימה כבוצעה.")
    SectionHeader("תאריך עברי")
    SwitchRow("להציג גם את התאריך העברי", settings.hebrewDates) { on -> onUpdate { it.copy(hebrewDates = on) } }
    Hint("בראש מסך הבית, וליד מועדים רחוקים משבוע. אחרי השקיעה הוא עובר ליום הבא.")
    ChoiceField(
        "עיר (לשקיעה ולזמני היום)", settings.placeName, com.londkirs.mazkirut.util.Places.all.map { it.name }, { it },
        { name -> onUpdate { it.copy(placeName = name) } }, Modifier.padding(vertical = 4.dp),
    )
}

@Composable
private fun ColumnScope.IntensitySection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    Hint("חל על תזכורות שסוג ההתראה שלהן \"אוטומטי\". אפשר תמיד לבחור סוג אחר למשימה מסוימת.")
    val options = listOf(
        Intensity.WEAK to ("חלש" to "התראה רגילה. רק דחוף ממש נפתח במסך מלא. \"ביצעת כבר?\" פעם אחת."),
        Intensity.MEDIUM to ("בינוני" to "חשוב נפתח במסך מלא, דחוף מצלצל כמו שעון. השאר רגיל."),
        Intensity.STRONG to ("חזק" to "הכל במסך מלא, חשוב ודחוף מצלצלים עד שעונים, ו\"ביצעת כבר?\" עד שעונים."),
        Intensity.CUSTOM to ("אישי" to "בוחרים בעצמך לכל רמת חשיבות, ובאילו שעות מותר מסך מלא."),
    )
    Column(Modifier.selectableGroup()) {
        options.forEach { (value, text) ->
            RadioRow(text.first, settings.intensity == value, { onUpdate { it.copy(intensity = value) } }, detail = text.second)
        }
    }
    if (settings.intensity == Intensity.CUSTOM) {
        val types = listOf(AlertType.GENTLE, AlertType.NORMAL, AlertType.FULL_SCREEN, AlertType.ALARM)
        SectionHeader("לכל רמת חשיבות")
        ChoiceField("רגילה", settings.custom.regular, types, Format::alertName, { t -> onUpdate { it.copy(custom = it.custom.copy(regular = t)) } }, Modifier.padding(vertical = 4.dp))
        ChoiceField("חשובה", settings.custom.important, types, Format::alertName, { t -> onUpdate { it.copy(custom = it.custom.copy(important = t)) } }, Modifier.padding(vertical = 4.dp))
        ChoiceField("דחופה", settings.custom.urgent, types, Format::alertName, { t -> onUpdate { it.copy(custom = it.custom.copy(urgent = t)) } }, Modifier.padding(vertical = 4.dp))
        val limited = settings.custom.loudFrom != null
        SwitchRow("מסך מלא ושעון רק בשעות מסוימות", limited) { on ->
            onUpdate { it.copy(custom = it.custom.copy(loudFrom = if (on) 8 * 60 else null, loudTo = if (on) 22 * 60 else null)) }
        }
        if (limited) {
            TimeRange(settings.custom.loudFrom ?: 480, settings.custom.loudTo ?: 1320) { from, to ->
                onUpdate { it.copy(custom = it.custom.copy(loudFrom = from, loudTo = to)) }
            }
        }
    }
}

@Composable
private fun ColumnScope.RemindersSection(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onTest: (AlertType) -> Unit,
) {
    ChoiceField(
        "סוג התראה למשימה חדשה", settings.defaultAlertType, AlertType.entries,
        { "${Format.alertName(it)} · ${Format.alertDescription(it)}" },
        { t -> onUpdate { it.copy(defaultAlertType = t) } }, Modifier.padding(vertical = 4.dp),
    )
    ChoiceField(
        "מתי להזכיר, כברירת מחדל", settings.defaultRemindBeforeMin, Format.remindBeforeOptions, Format::remindBefore,
        { m -> onUpdate { it.copy(defaultRemindBeforeMin = m) } }, Modifier.padding(vertical = 4.dp),
    )
    ChoiceField(
        "לשאול \"ביצעת כבר?\"", settings.followUpMinutes, listOf(0, 30, 60, 120),
        { when (it) { 0 -> "לא לשאול"; 30 -> "חצי שעה אחרי"; 60 -> "שעה אחרי"; else -> "שעתיים אחרי" } },
        { m -> onUpdate { it.copy(followUpMinutes = m) } }, Modifier.padding(vertical = 4.dp),
    )
    SectionHeader("תזכורת חשובה שלא עונים לה")
    ChoiceField(
        "לצלצל שוב כל", settings.repeatMinutes, listOf(0, 3, 5, 10, 15, 30),
        { if (it == 0) "לא לצלצל שוב" else "$it דקות" },
        { m -> onUpdate { it.copy(repeatMinutes = m) } }, Modifier.padding(vertical = 4.dp),
    )
    if (settings.repeatMinutes > 0) {
        ChoiceField(
            "עד כמה פעמים", settings.maxRepeats, listOf(1, 3, 5, 10, 0),
            { if (it == 0) "ללא הגבלה, עד שאענה" else "$it פעמים" },
            { n -> onUpdate { it.copy(maxRepeats = n) } }, Modifier.padding(vertical = 4.dp),
        )
    }
    SectionHeader("סוף היום")
    ChoiceField(
        "עד איזו שעה זה עדיין \"היום\"", settings.dayEndsHour, listOf(0, 1, 2, 3, 4),
        { if (it == 0) "חצות" else "%02d:00 בלילה".format(it) },
        { h -> onUpdate { it.copy(dayEndsHour = h) } }, Modifier.padding(vertical = 4.dp),
    )
    Hint("למי שהולך לישון אחרי חצות: עד השעה הזאת הרשימה של היום לא מתחלפת, ו\"מחר\" זה היום שאחרי השינה.")
    SectionHeader("בדיקה")
    var testType by remember { mutableStateOf(AlertType.ALARM) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        ChoiceField(
            "התראת בדיקה", testType, listOf(AlertType.GENTLE, AlertType.NORMAL, AlertType.FULL_SCREEN, AlertType.ALARM),
            Format::alertName, { testType = it }, Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = { onTest(testType) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("שליחה") }
    }
}

@Composable
private fun ColumnScope.SoundSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            if (uri != null) {
                val name = runCatching { RingtoneManager.getRingtone(context, uri)?.getTitle(context) }.getOrNull()
                onUpdate { it.copy(soundStyle = SoundStyle.CUSTOM, customSoundUri = uri.toString(), customSoundName = name) }
            }
        }
    }
    Hint("הצליל של תזכורות \"שעון מעורר\". הצלילים המסונתזים נוצרים באפליקציה עצמה.")
    Column(Modifier.selectableGroup()) {
        SoundStyle.entries.forEach { style ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    RadioRow(
                        style.label,
                        settings.soundStyle == style,
                        {
                            if (style == SoundStyle.CUSTOM) {
                                picker.launch(
                                    Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                                        .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM or RingtoneManager.TYPE_RINGTONE)
                                        .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "צליל לתזכורות")
                                )
                            } else onUpdate { it.copy(soundStyle = style) }
                        },
                        detail = if (style == SoundStyle.CUSTOM && settings.customSoundName != null) "נבחר: ${settings.customSoundName}" else style.description,
                    )
                }
                IconButton(
                    onClick = { AlarmRinger.preview(context, style, settings.customSoundUri) },
                    modifier = Modifier.semantics { contentDescription = "השמעת ${style.label}" },
                ) { Icon(Icons.Outlined.PlayArrow, contentDescription = null) }
            }
        }
    }
    SectionHeader("רטט")
    Column(Modifier.selectableGroup()) {
        VibrationStyle.entries.forEach { v ->
            RadioRow(v.label, settings.vibration == v, { onUpdate { it.copy(vibration = v) } })
        }
    }
    SectionHeader("עוצמה")
    Slider(
        value = settings.alarmVolume,
        onValueChange = { v -> onUpdate { it.copy(alarmVolume = v) } },
        valueRange = 0.1f..1f,
        modifier = Modifier.semantics { contentDescription = "עוצמת הצלצול" },
    )
    Hint("בזמן הצלצול המזכיר קובע את עוצמת השעון, ובסוף מחזיר אותה למה שהיה.")
    SwitchRow("לצלצל גם כשהטלפון על שקט", settings.ringOnSilent) { on -> onUpdate { it.copy(ringOnSilent = on) } }
    SwitchRow("הבהוב מסך כשאין צליל", settings.flashOnSilent) { on -> onUpdate { it.copy(flashOnSilent = on) } }
    if (settings.flashOnSilent) {
        SwitchRow("גם הבהוב פנס", settings.torchFlash) { on -> onUpdate { it.copy(torchFlash = on) } }
    }
}

@Composable
private fun ColumnScope.QuietSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    Hint("בשעות האלה תזכורות מגיעות בלי צליל ובלי מסך מלא, רק בשורת ההתראות.")
    SwitchRow("שעות שקט", settings.quietEnabled) { on -> onUpdate { it.copy(quietEnabled = on) } }
    if (settings.quietEnabled) {
        TimeRange(settings.quietStart, settings.quietEnd) { from, to -> onUpdate { it.copy(quietStart = from, quietEnd = to) } }
    }
}

@Composable
private fun ColumnScope.RitualsSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    Hint("ישיבת עבודה קצרה עם עצמך: מה יש היום, ומה להשאיר, לדחות או לוותר. מגיעה כהתראה שקטה.")
    RitualRow("טקס בוקר", settings.ritualMorning, 8 * 60) { m -> onUpdate { it.copy(ritualMorning = m) } }
    RitualRow("טקס צהריים", settings.ritualNoon, 13 * 60) { m -> onUpdate { it.copy(ritualNoon = m) } }
    RitualRow("טקס ערב", settings.ritualEvening, 21 * 60) { m -> onUpdate { it.copy(ritualEvening = m) } }
    SwitchRow("סיכום שבועי ביום שישי ב־12:00", settings.weeklySummary) { on -> onUpdate { it.copy(weeklySummary = on) } }
}

@Composable
private fun RitualRow(label: String, minute: Int?, default: Int, onChange: (Int?) -> Unit) {
    var pick by remember { mutableStateOf(false) }
    SwitchRow(label + (minute?.let { " · ${Format.time(it)}" } ?: ""), minute != null) { on -> onChange(if (on) default else null) }
    if (minute != null) {
        TextButton(onClick = { pick = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לשנות שעה") }
    }
    if (pick) TimePickDialog(label, minute ?: default, { onChange(it); pick = false }, { pick = false })
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.ZmanimSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    Hint("הזמנים מחושבים בטלפון, בלי אינטרנט ובלי GPS, לפי העיר שבוחרים.")
    ChoiceField(
        "עיר", settings.placeName, com.londkirs.mazkirut.util.Places.all.map { it.name }, { it },
        { name -> onUpdate { it.copy(placeName = name) } }, Modifier.padding(vertical = 4.dp),
    )
    SectionHeader("שבת וחג")
    SwitchRow("שקט מלא בשבת ובחג", settings.shabbatQuiet) { on -> onUpdate { it.copy(shabbatQuiet = on) } }
    Hint("מהדלקת נרות עד צאת השבת או החג שום דבר לא מצלצל. תזכורת שנופלת באמצע חוזרת במוצאי שבת.")
    SwitchRow("חוץ לארץ (יום טוב שני)", settings.abroad) { on -> onUpdate { it.copy(abroad = on) } }
    SectionHeader("התראה לפני זמן")
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
        com.londkirs.mazkirut.util.Zman.entries.forEach { z ->
            val on = z.name in settings.zmanAlerts
            androidx.compose.material3.FilterChip(
                selected = on,
                onClick = { onUpdate { it.copy(zmanAlerts = if (on) it.zmanAlerts - z.name else it.zmanAlerts + z.name) } },
                label = { Text(z.label) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
    ChoiceField(
        "כמה זמן לפני", settings.zmanLead, listOf(5, 10, 15, 20, 30, 45, 60), { "$it דקות" },
        { m -> onUpdate { it.copy(zmanLead = m) } }, Modifier.padding(vertical = 4.dp),
    )
    Hint("התראה רגילה ושקטה יחסית, לא שעון מעורר. בשבת ובחג אין התראות.")
    SectionHeader("אני בשרי")
    ChoiceField(
        "כמה שעות עד חלבי", settings.meatHours, listOf(1f, 3f, 5.5f, 6f),
        { if (it % 1f == 0f) "${it.toInt()} שעות" else "$it שעות" },
        { h -> onUpdate { it.copy(meatHours = h) } }, Modifier.padding(vertical = 4.dp),
    )
    Hint("מקיצור הדרך \"אני בשרי\" (לחיצה ארוכה על סמל האפליקציה). בסוף הזמן תגיע התראה.")
}

@Composable
private fun ColumnScope.LockSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    var setting by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    val locked = settings.lockHash != null
    Hint("קוד של ספרות בלבד (4 עד 8). התראות ושעון מעורר ממשיכים להגיע גם כשהאפליקציה נעולה, כדי שלא תפספס תזכורת.")
    Hint("חשוב: אם שוכחים את הקוד אין דרך לשחזר אותו. האפשרות היחידה היא למחוק את נתוני האפליקציה בהגדרות הטלפון.")
    if (!locked) {
        OutlinedButton(onClick = { setting = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("להגדיר קוד") }
    } else {
        Text("הנעילה פעילה ✓", style = MaterialTheme.typography.titleMedium)
        ChoiceField(
            "לנעול שוב אחרי שיצאתי מהאפליקציה", settings.lockAfterMin, listOf(0, 1, 5, 15),
            { if (it == 0) "מיד" else if (it == 1) "דקה" else "$it דק'" },
            { m -> onUpdate { it.copy(lockAfterMin = m) } }, Modifier.padding(vertical = 4.dp),
        )
        OutlinedButton(onClick = { setting = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("להחליף קוד") }
        TextButton(onClick = { removing = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לבטל נעילה") }
    }
    if (setting) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { setting = false }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
            com.londkirs.mazkirut.ui.SetPinScreen(
                onSet = { pin ->
                    val salt = com.londkirs.mazkirut.util.PinLock.newSalt()
                    onUpdate { it.copy(lockSalt = salt, lockHash = com.londkirs.mazkirut.util.PinLock.hash(pin, salt)) }
                    setting = false
                },
                onCancel = { setting = false },
            )
        }
    }
    if (removing) {
        val hash = settings.lockHash
        val salt = settings.lockSalt
        if (hash != null && salt != null) {
            androidx.compose.ui.window.Dialog(onDismissRequest = { removing = false }, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
                com.londkirs.mazkirut.ui.LockScreen(salt, hash) {
                    onUpdate { it.copy(lockHash = null, lockSalt = null) }
                    removing = false
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.DataSection(onCleanDone: () -> Unit, onDeleteAll: () -> Unit) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }
    var confirmClean by remember { mutableStateOf(false) }
    var confirmAll by remember { mutableStateOf(false) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        message = try {
            com.londkirs.mazkirut.data.local.Backup.export(context, uri)
            "הגיבוי נשמר. כדאי לשמור אותו גם מחוץ לטלפון (כונן, מייל לעצמך)."
        } catch (e: Exception) { "השמירה לא הצליחה. נסה מקום אחר." }
    }
    val load = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingRestore = uri }
    Hint("קובץ אחד עם כל המשימות, הרשימות, ההרגלים, הפרויקטים, המגירה, התמונות וההגדרות.")
    OutlinedButton(onClick = { save.launch("mazkirut-backup-${java.time.LocalDate.now()}.zip") }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("לשמור גיבוי") }
    OutlinedButton(onClick = { load.launch(arrayOf("application/zip", "application/octet-stream")) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("לטעון גיבוי") }
    message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
    SectionHeader("ניקוי")
    OutlinedButton(onClick = { confirmClean = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("לנקות משימות שהסתיימו") }
    TextButton(onClick = { confirmAll = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("למחוק הכל", color = MaterialTheme.colorScheme.error) }

    pendingRestore?.let { uri ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text("לטעון את הגיבוי?") },
            text = { Text("הכל בטלפון יוחלף במה שבקובץ, והאפליקציה תיפתח מחדש. מה שנוסף מאז הגיבוי יימחק.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingRestore = null
                    try { com.londkirs.mazkirut.data.local.Backup.restore(context, uri) } catch (e: Exception) { message = "הטעינה לא הצליחה. הקובץ לא נראה כמו גיבוי של צועדים ביחד." }
                }) { Text("לטעון") }
            },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text("ביטול") } },
        )
    }
    if (confirmClean) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmClean = false },
            title = { Text("לנקות?") },
            text = { Text("משימות שבוצעו או סומנו \"לא רלוונטי\" יימחקו מהרשימה. הרגלים, פרויקטים ותזכורות חוזרות נשארים.") },
            confirmButton = { TextButton(onClick = { confirmClean = false; onCleanDone() }) { Text("לנקות") } },
            dismissButton = { TextButton(onClick = { confirmClean = false }) { Text("ביטול") } },
        )
    }
    if (confirmAll) {
        var typed by remember { mutableStateOf("") }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmAll = false },
            title = { Text("למחוק הכל?") },
            text = {
                Column {
                    Text("כל המשימות, הרשימות, ההרגלים, הפרויקטים והמגירה יימחקו לצמיתות. ההגדרות נשארות. כדי לאשר, כתוב: למחוק")
                    androidx.compose.material3.OutlinedTextField(typed, { typed = it }, singleLine = true)
                }
            },
            confirmButton = { TextButton(enabled = typed.trim() == "למחוק", onClick = { confirmAll = false; onDeleteAll() }) { Text("למחוק", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmAll = false }) { Text("ביטול") } },
        )
    }
}

@Composable
private fun ColumnScope.CallSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    val context = LocalContext.current
    val perms = arrayOf(
        android.Manifest.permission.READ_PHONE_STATE,
        android.Manifest.permission.READ_CALL_LOG,
        android.Manifest.permission.READ_CONTACTS,
    )
    fun granted() = perms.all { androidx.core.content.ContextCompat.checkSelfPermission(context, it) == android.content.pm.PackageManager.PERMISSION_GRANTED }
    var ok by remember { mutableStateOf(granted()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        ok = granted()
        if (ok) onUpdate { it.copy(callCard = true) }
    }
    Hint("כשמתקשר (או שאתה מתקשר ל)מישהו שיש עליו פתק במגירה (\"להגיד לו ש…\", או חוב), הפתק קופץ עם רטט קצר.")
    Hint("בשביל זה צריך לדעת מי בשיחה: הרשאת מצב שיחה, יומן שיחות ואנשי קשר. הכל נבדק ונשמר רק בטלפון.")
    SwitchRow("להציג את הפתק בזמן השיחה", settings.callCard && ok) { on ->
        if (!on) onUpdate { it.copy(callCard = false) }
        else if (granted()) onUpdate { it.copy(callCard = true) } else launcher.launch(perms)
    }
}

@Composable
private fun ColumnScope.AccountSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    val context = LocalContext.current
    val account = com.londkirs.mazkirut.data.sync.Account
    val sync = context.applicationContext.let { (it as com.londkirs.mazkirut.MazkirutApp).sync }
    val user by remember { account.observe(context) }.collectAsStateWithLifecycle(account.current())
    val state by sync.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    fun activity(): android.app.Activity? {
        var c: android.content.Context? = context
        while (c is android.content.ContextWrapper) { if (c is android.app.Activity) return c; c = c.baseContext }
        return null
    }
    Hint("נכנסים עם חשבון Google שבטלפון, ואז המשימות והרשימות זהות בכל מכשיר שנכנסת בו. גם בלי אינטרנט הכול עובד, והשינויים יוצאים כשיש חיבור.")
    if (!account.configured(context)) {
        Hint("הכניסה עוד לא הוגדרה בפרויקט Firebase של האפליקציה. אחרי שתופעל שם, תופיע כאן כניסה עם Google.")
        return
    }
    val u = user
    if (u == null) {
        Button(
            enabled = !busy,
            onClick = {
                val a = activity() ?: return@Button
                busy = true; message = null
                scope.launch {
                    message = when (val r = account.signIn(a)) {
                        com.londkirs.mazkirut.data.sync.Account.Result.Ok -> null
                        com.londkirs.mazkirut.data.sync.Account.Result.Cancelled -> null
                        is com.londkirs.mazkirut.data.sync.Account.Result.Failed -> "הכניסה לא הצליחה: ${r.message}"
                    }
                    busy = false
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) { Text(if (busy) "נכנס…" else "כניסה עם Google") }
    } else {
        Text(u.name.ifBlank { u.email }, style = MaterialTheme.typography.titleMedium)
        if (u.name.isNotBlank()) Hint(u.email)
        val status = when (state.phase) {
            com.londkirs.mazkirut.data.sync.SyncManager.Phase.CONNECTING -> "מתחבר…"
            com.londkirs.mazkirut.data.sync.SyncManager.Phase.SYNCED -> "מסונכרן" + syncTime(state.lastSync)
            com.londkirs.mazkirut.data.sync.SyncManager.Phase.ERROR -> "הסנכרון נתקע: ${state.error.orEmpty()}"
            com.londkirs.mazkirut.data.sync.SyncManager.Phase.OFF -> "לא מסונכרן"
        }
        Text(status, style = MaterialTheme.typography.bodyLarge)
        OutlinedButton(onClick = { sync.syncNow() }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("לסנכרן עכשיו") }
        TextButton(onClick = { scope.launch { account.signOut(context) } }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("יציאה מהחשבון") }
        Hint("ביציאה המשימות נשארות בטלפון הזה. הן רק מפסיקות להתעדכן מול המכשירים האחרים.")
    }
    message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    SectionHeader("התראות שמגיעות מאחרים")
    Hint("משימה שמישהו העביר לך, או התראה שהקפיץ, לא תהיה רועשת יותר מזה. השולח בוחר, ואתה קובע את התקרה.")
    Column(Modifier.selectableGroup()) {
        listOf(AlertType.GENTLE, AlertType.NORMAL, AlertType.FULL_SCREEN, AlertType.ALARM).forEach { t ->
            RadioRow(com.londkirs.mazkirut.util.Format.alertName(t), settings.incomingMax == t, { onUpdate { it.copy(incomingMax = t) } })
        }
    }
    SectionHeader("מה מסתנכרן")
    Hint("משימות, רשימות וקניות, תזכורות חוזרות, הרגלים וימי ההרגלים, מסלולים, פרויקטים ושלביהם, סדר יום והמגירה. לא מסתנכרנים: תמונות וההגדרות (כל טלפון שומר את שלו).")
}

private fun syncTime(at: Long): String {
    if (at <= 0L) return ""
    val t = java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
    return " · " + com.londkirs.mazkirut.util.Format.date(t.toLocalDate().toEpochDay()) + " " + com.londkirs.mazkirut.util.Format.time(t.hour * 60 + t.minute)
}

@Composable
private fun ColumnScope.FocusSection(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit) {
    val context = LocalContext.current
    val card = com.londkirs.mazkirut.receiver.FocusCardReceiver
    var allowed by remember { mutableStateOf(card.usageAllowed(context)) }
    var waitingForAccess by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                allowed = card.usageAllowed(context)
                // Coming back from the phone's settings with access given: turn it on as asked.
                if (waitingForAccess && allowed) {
                    waitingForAccess = false
                    onUpdate { it.copy(focusCard = true) }
                    card.sync(context, true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    Hint("אחרי זמן ארוך באחת האפליקציות שבחרת, קופץ כרטיס עדין: \"זה המקום שבו רצית להיות?\", עם המשימה הבאה. אפשר לחזור למשימה, לבקש עוד רבע שעה, או לענות \"אני בסדר\".")
    Hint("בשביל זה הטלפון צריך לתת \"גישה לנתוני שימוש\". האפליקציה בודקת רק איזו אפליקציה פתוחה ומאיזו שעה. שום דבר לא יוצא מהטלפון.")
    SwitchRow("להפעיל את כרטיס המיקוד", settings.focusCard && allowed) { on ->
        if (!on) {
            onUpdate { it.copy(focusCard = false) }
            card.sync(context, false)
        } else if (card.usageAllowed(context)) {
            onUpdate { it.copy(focusCard = true) }
            card.sync(context, true)
        } else {
            waitingForAccess = true
            runCatching {
                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
    if (settings.focusCard && !allowed) Hint("הגישה לנתוני שימוש כבויה, אז הכרטיס לא יקפוץ. אפשר להדליק אותה שוב במתג.")
    if (settings.focusCard && allowed && !com.londkirs.mazkirut.alarm.Permissions.overlayAllowed(context)) {
        Hint("בלי \"הצגה מעל אפליקציות\" הכרטיס מגיע כהתראה בלבד. כדי שייפתח על המסך:")
        OutlinedButton(
            onClick = { runCatching { context.startActivity(com.londkirs.mazkirut.alarm.Permissions.settingsIntent(context, Need.OVERLAY)) } },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text("לאשר הצגה מעל אפליקציות") }
    }
    SectionHeader("אחרי כמה זמן")
    ChoiceField(
        "זמן רצוף באפליקציה", settings.focusMinutes, listOf(10, 15, 20, 30, 45, 60, 90), { com.londkirs.mazkirut.util.Format.duration(it) },
        { m -> onUpdate { it.copy(focusMinutes = m) } }, Modifier.padding(vertical = 4.dp),
    )
    SectionHeader("באילו אפליקציות")
    val names = remember(settings.focusApps) { settings.focusApps.map { card.appLabel(context, it) }.sorted() }
    Hint(if (names.isEmpty()) "עוד לא נבחרו אפליקציות." else names.joinToString(", "))
    OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("לבחור אפליקציות") }
    if (picking) FocusAppsDialog(settings.focusApps, onDone = { chosen -> picking = false; onUpdate { it.copy(focusApps = chosen) } }, onDismiss = { picking = false })
}

@Composable
private fun FocusAppsDialog(initial: Set<String>, onDone: (Set<String>) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val apps = remember { com.londkirs.mazkirut.receiver.FocusCardReceiver.launchableApps(context) }
    var chosen by remember { mutableStateOf(initial) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("באילו אפליקציות לשים לב?") },
        text = {
            androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(apps.size) { i ->
                    val (pkg, label) = apps[i]
                    val on = pkg in chosen
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(on, role = Role.Checkbox) { chosen = if (it) chosen + pkg else chosen - pkg },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.material3.Checkbox(checked = on, onCheckedChange = null)
                        Spacer(Modifier.width(8.dp))
                        Text(label)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onDone(chosen) }) { Text("שמירה") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } },
    )
}

@Composable
private fun ColumnScope.DeviceSection(onFixPermission: (Need) -> Unit) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh++ }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    Hint("האפליקציה מבקשת הרשאה רק כשצריך אותה. כאן אפשר לראות מה מופעל.")
    Need.entries.filter { Permissions.applies(it) }.forEach { need ->
        // `refresh` is read so the row recomposes after returning from system settings.
        val granted = refresh >= 0 && Permissions.isGranted(context, need)
        PermissionRow(need, granted, onFix = { onFixPermission(need) })
    }
}

@Composable
private fun ColumnScope.AboutSection(onReplayGuide: () -> Unit) {
    val context = LocalContext.current
    Text(
        "צועדים ביחד · גרסה ${versionName(context)}\nכל המשימות נשמרות רק בטלפון הזה.",
        style = MaterialTheme.typography.bodyLarge,
    )
    TextButton(onClick = { onReplayGuide() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("להציג שוב את המדריך") }
    SectionHeader("מה חדש בעדכון הזה")
    Hint("חדש: יעדים ← שעונים מעוררים. יוצרים שעון דרך אפליקציית השעון של Android, ובכפתור נפרד פותחים את רשימת השעונים המקורית כדי להפעיל, לכבות, לערוך או למחוק. הצלצול מנוהל על ידי שעון המכשיר.")
    Hint("בשורת ההוספה בבית: לחיצה רגילה על כפתור הרשימה מוסיפה גם למשימות הכלליות וגם לרשימה היומית. לחיצה ארוכה מוסיפה רק למשימות הכלליות.")
}

// ---------------- small building blocks ----------------

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 4.dp),
    )
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun TimeRange(from: Int, to: Int, onChange: (Int, Int) -> Unit) {
    var pick by remember { mutableStateOf<Int?>(null) } // 0 = from, 1 = to
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { pick = 0 }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("מ־${Format.time(from)}") }
        Spacer(Modifier.width(8.dp))
        OutlinedButton(onClick = { pick = 1 }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("עד ${Format.time(to)}") }
    }
    when (pick) {
        0 -> TimePickDialog("התחלה", from, onPick = { onChange(it, to); pick = null }, onDismiss = { pick = null })
        1 -> TimePickDialog("סוף", to, onPick = { onChange(from, it); pick = null }, onDismiss = { pick = null })
    }
}

private fun versionName(context: Context): String =
    try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }

@Composable
private fun PermissionRow(need: Need, granted: Boolean, onFix: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (granted) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                contentDescription = if (granted) "מופעל" else "לא מופעל",
                tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(needTitle(need), style = MaterialTheme.typography.bodyLarge)
                if (!granted) {
                    Text(needExplanation(need), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (!granted) {
                TextButton(onClick = onFix, modifier = Modifier.heightIn(min = 48.dp)) { Text("הפעלה") }
            }
        }
    }
}
