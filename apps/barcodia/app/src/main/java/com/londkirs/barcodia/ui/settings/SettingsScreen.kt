package com.londkirs.barcodia.ui.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.BurstMode
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.londkirs.barcodia.tile.ScanTileService
import com.londkirs.barcodia.ui.components.InfoDialog
import com.londkirs.barcodia.widget.WidgetUpdater
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.londkirs.barcodia.data.AppSettings
import com.londkirs.barcodia.data.ThemeMode
import com.londkirs.barcodia.data.StartScreen
import com.londkirs.barcodia.data.AutoActionKinds
import com.londkirs.barcodia.data.CommonFormats
import com.londkirs.barcodia.core.ContentKind
import com.londkirs.barcodia.ui.components.kindIcon
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Verified
import com.londkirs.barcodia.model.BarcodeCategory
import com.londkirs.barcodia.model.BarcodeType
import com.londkirs.barcodia.ui.AppViewModel
import com.londkirs.barcodia.ui.components.AppTopBar
import com.londkirs.barcodia.ui.components.SectionTitle

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val s by vm.settingsStore.settings.collectAsState()
    fun up(t: (AppSettings) -> AppSettings) = vm.settingsStore.update(t)

    Scaffold(topBar = { AppTopBar("הגדרות", onBack = { vm.pop() }) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(),
        ) {
            SectionTitle("גישה מהירה לסריקה")
            QuickAccessGroup(vm)

            SectionTitle("מסך הפתיחה")
            Group {
                Column(Modifier.padding(16.dp)) {
                    Text("מה יוצג כשפותחים את האפליקציה", style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StartScreen.entries.forEach { m ->
                            FilterChip(selected = s.startScreen == m, onClick = { up { it.copy(startScreen = m) } }, label = { Text(m.label) })
                        }
                    }
                    Text(
                        "הווידג'ט וכפתור מרכז ההתראות תמיד פותחים ישר את המצלמה.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SectionTitle("פעולה אוטומטית אחרי סריקה")
            Text(
                "מה לעשות מיד כשנסרק ברקוד, בלי ללחוץ על כלום. כבוי = מוצג מסך התוצאה, ואתם מחליטים. (לא פועל בסריקה רציפה)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            Group {
                AutoActionKinds.forEachIndexed { i, (kind, label) ->
                    if (i > 0) Divider()
                    ToggleRow(kindIcon(kind), kind.label, label, kind in s.autoActions) { v ->
                        up { it.copy(autoActions = if (v) it.autoActions + kind else it.autoActions - kind) }
                    }
                }
            }
            if (ContentKind.URL in s.autoActions) {
                Text(
                    "שימו לב: קישורים ייפתחו מיד, בלי בדיקה מראש. פתחו רק ברקודים ממקור שאתם סומכים עליו.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            SectionTitle("צילום הברקוד")
            Group {
                ToggleRow(Icons.Filled.PhotoCamera, "שמירת צילום של כל סריקה", "הצילום נשמר עם הברקוד בהיסטוריה (במכשיר בלבד)", s.saveScanPhoto) { v ->
                    up { it.copy(saveScanPhoto = v) }
                }
                Divider()
                ToggleRow(Icons.Filled.PhotoLibrary, "שמירת הצילום גם בגלריה", "עותק נשמר אוטומטית בתמונות › Barcode Offline", s.photoToGallery) { v ->
                    up { it.copy(photoToGallery = v, saveScanPhoto = if (v) true else it.saveScanPhoto) }
                }
            }

            SectionTitle("מראה")
            Group {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (s.themeMode == ThemeMode.DARK) Icons.Filled.DarkMode else Icons.Filled.LightMode, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.size(16.dp))
                    Column {
                        Text("ערכת נושא", style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { m ->
                                FilterChip(selected = s.themeMode == m, onClick = { up { it.copy(themeMode = m) } }, label = { Text(m.label) })
                            }
                        }
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Divider()
                    ToggleRow(Icons.Filled.Palette, "צבעים מהטפט", "התאמת צבעי האפליקציה לצבעי המכשיר", s.dynamicColor) { v -> up { it.copy(dynamicColor = v) } }
                }
                Divider()
                ToggleRow(Icons.Filled.TouchApp, "כפתורים גדולים", "כפתורי סריקה גדולים יותר — נוח ונגיש", s.largeControls) { v -> up { it.copy(largeControls = v) } }
            }

            SectionTitle("סריקה")
            Group {
                ToggleRow(Icons.Filled.Vibration, "רטט בסריקה", "רטט קצר כשברקוד מזוהה", s.vibrate) { v -> up { it.copy(vibrate = v) } }
                Divider()
                ToggleRow(Icons.AutoMirrored.Filled.VolumeUp, "צליל בסריקה", "צפצוף קצר כשברקוד מזוהה", s.beep) { v -> up { it.copy(beep = v) } }
                Divider()
                ToggleRow(Icons.Filled.ContentCopy, "העתקה אוטומטית", "כל ברקוד שנסרק מועתק ללוח מיד", s.autoCopy) { v -> up { it.copy(autoCopy = v) } }
                Divider()
                ToggleRow(Icons.Filled.Link, "אישור לפני פתיחת קישור", "הגנה מקישורים זדוניים: מציג את הכתובת לפני שפותחים", s.confirmLinks) { v -> up { it.copy(confirmLinks = v) } }
                Divider()
                ToggleRow(Icons.Filled.BurstMode, "סריקה רציפה כברירת מחדל", "פתיחת הסורק במצב איסוף ברקודים", s.continuousDefault) { v -> up { it.copy(continuousDefault = v) } }
                Divider()
                ToggleRow(Icons.Filled.ScreenLockPortrait, "מסך דולק בזמן סריקה", "המסך לא ייכבה כשהמצלמה פתוחה", s.keepScreenOn) { v -> up { it.copy(keepScreenOn = v) } }
                Divider()
                ToggleRow(Icons.Filled.CropFree, "זיהוי רק בתוך המסגרת", "כבוי: נסרק כל מה שהמצלמה רואה. פעיל: רק מה שבתוך הריבוע — פחות זיהויים שגויים", s.frameOnly) { v -> up { it.copy(frameOnly = v) } }
                Divider()
                ToggleRow(Icons.Filled.Verified, "אימות כפול לברקודים קוויים", "ברקוד קווי נקלט רק אחרי שנקרא זהה פעמיים (מומלץ)", s.confirmLinear) { v -> up { it.copy(confirmLinear = v) } }
                Divider()
                ToggleRow(Icons.Filled.AutoAwesome, "סריקה מעמיקה", "מזהה גם ברקודים הפוכים, קטנים או פגומים — אבל עלול לזהות דברים שאינם ברקוד", s.tryHarder) { v -> up { it.copy(tryHarder = v) } }
            }

            SectionTitle("סוגי ברקוד לזיהוי")
            Text(
                "כברירת מחדל פעילים רק הסוגים הנפוצים. כל סוג נוסף מגדיל את הסיכוי לזיהוי שגוי — הפעילו רק מה שאתם צריכים.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 6.dp),
            )
            Group {
                FlowRow(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    TextButton(onClick = { up { it.copy(enabledFormats = CommonFormats) } }) { Text("נפוצים (מומלץ)") }
                    TextButton(onClick = { up { it.copy(enabledFormats = BarcodeType.entries.toSet()) } }) { Text("הכול") }
                    TextButton(onClick = {
                        up { it.copy(enabledFormats = BarcodeType.entries.filter { t -> t.category != BarcodeCategory.LINEAR }.toSet()) }
                    }) { Text("דו־ממדיים בלבד") }
                    TextButton(onClick = { up { it.copy(enabledFormats = BarcodeType.entries.filter { t -> t.isProductCode }.toSet()) } }) {
                        Text("מוצרים בלבד")
                    }
                }
                // Common types first, then the rest.
                BarcodeType.entries.sortedBy { if (it in CommonFormats) 0 else 1 }.forEach { t ->
                    val checked = t in s.enabledFormats
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(role = Role.Checkbox) {
                                up {
                                    val next = if (checked) it.enabledFormats - t else it.enabledFormats + t
                                    it.copy(enabledFormats = next.ifEmpty { setOf(BarcodeType.QR_CODE) })
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null)
                        Spacer(Modifier.size(8.dp))
                        Text(t.hebName, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            if (t in CommonFormats) "נפוץ · ${t.category.label}" else t.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (t in CommonFormats) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            SectionTitle("היסטוריה")
            Group {
                ToggleRow(Icons.Filled.History, "שמירת היסטוריה", "שמירת הברקודים שנסרקו ונוצרו במכשיר בלבד", s.saveHistory) { v -> up { it.copy(saveHistory = v) } }
            }

            SectionTitle("מתקדם")
            Group {
                ToggleRow(Icons.Filled.Tune, "הצגת ההדרכה בפתיחה הבאה", "מסכי ההיכרות יוצגו שוב", !s.onboardingDone) { v -> up { it.copy(onboardingDone = !v) } }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun QuickAccessGroup(vm: AppViewModel) {
    val context = LocalContext.current
    var help by remember { mutableStateOf<String?>(null) }
    val pinSupported = remember { WidgetUpdater.canPin(context) }
    Group {
        ActionRow(Icons.Filled.QrCodeScanner, "קיצור דרך לסריקה", "סמל אחד במסך הבית שפותח ישר את המצלמה") {
            if (!WidgetUpdater.requestScanShortcut(context)) help = SHORTCUT_HELP
        }
        Divider()
        ActionRow(Icons.Filled.Widgets, "וידג'ט סריקה קטן", "ריבוע אחד (1×1) עם כפתור סריקה") {
            if (!(pinSupported && WidgetUpdater.requestPin(context, WidgetUpdater.Kind.ICON))) help = WIDGET_HELP
        }
        Divider()
        ActionRow(Icons.Filled.Widgets, "וידג'ט פעולות מהירות", "כפתור סריקה גדול, סריקה מתמונה, יצירה והיסטוריה") {
            if (!(pinSupported && WidgetUpdater.requestPin(context, WidgetUpdater.Kind.QUICK))) help = WIDGET_HELP
        }
        Divider()
        ActionRow(Icons.Filled.QrCode2, "וידג'ט ברקוד מועדף", "מציג ברקוד מוכן לסריקה, למשל Wi‑Fi לאורחים") {
            if (!(pinSupported && WidgetUpdater.requestPin(context, WidgetUpdater.Kind.FAVORITE))) help = WIDGET_HELP
        }
        Divider()
        ActionRow(Icons.Filled.Notifications, "כפתור סריקה במרכז ההתראות", "פותח את המצלמה ישר מהווילון העליון") {
            val asked = ScanTileService.requestAdd(context) { ok -> if (ok) vm.toast("הכפתור נוסף למרכז ההתראות") }
            if (!asked) help = TILE_HELP
        }
    }
    help?.let { InfoDialog("איך מוסיפים", it) { help = null } }
}

private const val WIDGET_HELP =
    "לחיצה ארוכה על אזור ריק במסך הבית › וידג'טים › ברקוד אופליין › גוררים את הווידג'ט אל המסך."

private const val SHORTCUT_HELP =
    "לחיצה ארוכה על סמל האפליקציה במסך הבית › גוררים את \"סריקה\" מהתפריט שנפתח אל מסך הבית."

private const val TILE_HELP =
    "מושכים את מרכז ההתראות למטה פעמיים › לוחצים על סמל העיפרון (עריכה) › גוררים את \"סריקת ברקוד\" לאזור הכפתורים."

@Composable
private fun ActionRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.size(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Filled.AddCircleOutline, contentDescription = "הוספה", tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun Group(content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
    ) { Column { content() } }
}

@Composable
private fun Divider() = HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

@Composable
private fun ToggleRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Switch) { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.size(16.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.size(8.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}
