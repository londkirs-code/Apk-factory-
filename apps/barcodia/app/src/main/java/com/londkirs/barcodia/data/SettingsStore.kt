package com.londkirs.barcodia.data

import android.content.Context
import com.londkirs.barcodia.core.ContentKind
import com.londkirs.barcodia.model.BarcodeCategory
import com.londkirs.barcodia.model.BarcodeType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) { SYSTEM("לפי המערכת"), LIGHT("בהיר"), DARK("כהה") }

/** Screen shown when the app opens. Names match [com.londkirs.barcodia.ui.Tab]. */
enum class StartScreen(val label: String) { SCAN("סריקה (מצלמה)"), CREATE("יצירה"), HISTORY("היסטוריה"), GUIDE("מדריך") }

/** Content kinds that can be acted on automatically right after a scan, with a short explanation. */
val AutoActionKinds: List<Pair<ContentKind, String>> = listOf(
    ContentKind.URL to "קישור — נפתח מיד בדפדפן",
    ContentKind.WIFI to "Wi‑Fi — מתחבר לרשת מיד",
    ContentKind.SMS to "SMS — נפתחת הודעה מוכנה, נשאר רק ללחוץ שליחה",
    ContentKind.PHONE to "טלפון — נפתח החייגן עם המספר",
    ContentKind.EMAIL to "אימייל — נפתח מייל מוכן לשליחה",
    ContentKind.CONTACT to "איש קשר — נפתח מסך השמירה באנשי הקשר",
    ContentKind.EVENT to "אירוע — נפתח מסך ההוספה ליומן",
    ContentKind.GEO to "מיקום — נפתח במפה",
)

/** The most common symbologies. Rare linear types cause false detections, so they are off by default. */
val CommonFormats: Set<BarcodeType> = setOf(
    BarcodeType.QR_CODE, BarcodeType.DATA_MATRIX, BarcodeType.AZTEC, BarcodeType.PDF_417,
    BarcodeType.EAN_13, BarcodeType.EAN_8, BarcodeType.UPC_A, BarcodeType.UPC_E, BarcodeType.CODE_128,
)

private val ProductFormats = BarcodeType.entries.filter { it.isProductCode }.toSet()

val ScanPresets = listOf(
    "נפוצים (מומלץ)" to CommonFormats,
    "QR ומוצרים בחנויות" to (ProductFormats + BarcodeType.QR_CODE),
    "הכול" to BarcodeType.entries.toSet(),
    "דו־ממדיים בלבד" to BarcodeType.entries.filter { it.category != BarcodeCategory.LINEAR }.toSet(),
    "מוצרים בלבד" to ProductFormats,
    "משלוחים ומחסן" to setOf(BarcodeType.CODE_128, BarcodeType.CODE_39, BarcodeType.ITF, BarcodeType.DATA_MATRIX, BarcodeType.PDF_417, BarcodeType.QR_CODE),
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val vibrate: Boolean = true,
    val beep: Boolean = false,
    val autoCopy: Boolean = false,
    val saveHistory: Boolean = true,
    val keepScreenOn: Boolean = true,
    val tryHarder: Boolean = false,
    val continuousDefault: Boolean = false,
    val confirmLinks: Boolean = true,
    val enabledFormats: Set<BarcodeType> = CommonFormats,
    val onboardingDone: Boolean = false,
    val largeControls: Boolean = false,
    val startScreen: StartScreen = StartScreen.SCAN,
    /** Only decode inside the on-screen frame (removes most false detections). */
    val frameOnly: Boolean = false,
    /** Linear (1D) codes must be read identically twice before they are accepted. */
    val confirmLinear: Boolean = true,
    val autoActions: Set<ContentKind> = emptySet(),
    /** Keep the camera photo of every scanned barcode with its history entry. */
    val saveScanPhoto: Boolean = true,
    /** Also copy that photo to the phone's gallery (Pictures/Barcodia). */
    val photoToGallery: Boolean = false,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun load(): AppSettings {
        val d = AppSettings()
        // v2: version 1 enabled all 20 symbologies and "try harder", which produced false detections.
        // Move existing users to the new, safer defaults once.
        if (prefs.getInt("schema", 1) < 2) {
            prefs.edit().remove("formats").remove("tryHarder").putInt("schema", 2).apply()
        }
        // v3: scan the whole camera picture by default (user request), not only the frame.
        if (prefs.getInt("schema", 1) < 3) {
            prefs.edit().remove("frameOnly").putInt("schema", 3).apply()
        }
        val formats = prefs.getStringSet("formats", null)
            ?.mapNotNull { BarcodeType.byName(it) }?.toSet()
            ?.takeIf { it.isNotEmpty() } ?: d.enabledFormats
        val auto = prefs.getStringSet("autoActions", null)
            ?.mapNotNull { n -> ContentKind.entries.firstOrNull { it.name == n } }?.toSet() ?: d.autoActions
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
            startScreen = runCatching { StartScreen.valueOf(prefs.getString("startScreen", d.startScreen.name)!!) }.getOrDefault(d.startScreen),
            frameOnly = prefs.getBoolean("frameOnly", d.frameOnly),
            confirmLinear = prefs.getBoolean("confirmLinear", d.confirmLinear),
            autoActions = auto,
            saveScanPhoto = prefs.getBoolean("saveScanPhoto", d.saveScanPhoto),
            photoToGallery = prefs.getBoolean("photoToGallery", d.photoToGallery),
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
            .putString("startScreen", s.startScreen.name)
            .putBoolean("frameOnly", s.frameOnly)
            .putBoolean("confirmLinear", s.confirmLinear)
            .putStringSet("autoActions", s.autoActions.map { it.name }.toSet())
            .putBoolean("saveScanPhoto", s.saveScanPhoto)
            .putBoolean("photoToGallery", s.photoToGallery)
            .putInt("schema", 3)
            .apply()
    }
}
