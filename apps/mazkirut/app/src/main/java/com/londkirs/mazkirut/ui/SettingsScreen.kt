package com.londkirs.mazkirut.ui

import android.content.Context
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.londkirs.mazkirut.data.AlertType
import com.londkirs.mazkirut.data.AppSettings
import com.londkirs.mazkirut.data.ThemeMode
import com.londkirs.mazkirut.reminders.Need
import com.londkirs.mazkirut.reminders.Permissions

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onManageLists: () -> Unit,
    onTestNotification: (AlertType) -> Unit,
    onFixPermission: (Need) -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    // Re-read permission state whenever the screen comes back to the foreground.
    var refresh by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) refresh++ }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
    ) {
        SectionHeader("מראה")
        Column(Modifier.selectableGroup()) {
            ThemeMode.entries.forEach { mode ->
                RadioRow(
                    label = when (mode) {
                        ThemeMode.SYSTEM -> "לפי הטלפון"
                        ThemeMode.LIGHT -> "בהיר"
                        ThemeMode.DARK -> "כהה"
                    },
                    selected = settings.themeMode == mode,
                    onClick = { onUpdate { it.copy(themeMode = mode) } },
                )
            }
        }
        Text(
            "גודל הטקסט נקבע לפי הגדרת הגופן בטלפון.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 4.dp),
        )

        SectionHeader("התראות")
        ChoiceField(
            label = "סוג התראה למשימה חדשה",
            selected = settings.defaultAlertType,
            options = AlertType.entries,
            optionLabel = { "${Format.alertName(it)} · ${Format.alertDescription(it)}" },
            onSelect = { type -> onUpdate { it.copy(defaultAlertType = type) } },
            modifier = Modifier.padding(vertical = 4.dp),
        )
        ChoiceField(
            label = "מתי להזכיר, כברירת מחדל",
            selected = settings.defaultRemindBeforeMin,
            options = Format.remindBeforeOptions,
            optionLabel = Format::remindBefore,
            onSelect = { min -> onUpdate { it.copy(defaultRemindBeforeMin = min) } },
            modifier = Modifier.padding(vertical = 4.dp),
        )
        var testType by remember { mutableStateOf(settings.defaultAlertType) }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
            ChoiceField(
                label = "התראת בדיקה",
                selected = testType,
                options = AlertType.entries,
                optionLabel = Format::alertName,
                onSelect = { testType = it },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = { onTestNotification(testType) }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("שליחה")
            }
        }

        SectionHeader("הרשאות")
        Text(
            "האפליקציה מבקשת הרשאה רק כשצריך אותה. כאן אפשר לראות מה מופעל.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Need.entries.filter { Permissions.applies(it) }.forEach { need ->
            // `refresh` is read so the row recomposes after returning from system settings.
            val granted = refresh >= 0 && Permissions.isGranted(context, need)
            PermissionRow(need, granted, onFix = { onFixPermission(need) })
        }

        SectionHeader("רשימות")
        OutlinedButton(onClick = onManageLists, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text("ניהול רשימות")
        }

        SectionHeader("בקרוב")
        Text(
            "שקט ושבת, חשבון, סנכרון בין מכשירים, שיתוף והוספה בדיבור יגיעו בעדכונים הבאים.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionHeader("אודות")
        Text(
            "מזכירות · גרסה ${versionName(context)}\nכל המשימות נשמרות רק בטלפון הזה.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
    }
}

private fun versionName(context: Context): String =
    try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }

fun needTitle(need: Need) = when (need) {
    Need.NOTIFICATIONS -> "התראות"
    Need.EXACT_ALARMS -> "תזכורות בזמן מדויק"
    Need.FULL_SCREEN -> "התראה במסך מלא"
    Need.BATTERY -> "סוללה ללא הגבלה"
}

fun needExplanation(need: Need) = when (need) {
    Need.NOTIFICATIONS -> "כדי שתזכורות יופיעו בטלפון, צריך לאפשר לאפליקציה לשלוח התראות."
    Need.EXACT_ALARMS -> "כדי שהתזכורת תגיע בדיוק בזמן ולא באיחור של כמה דקות, צריך לאשר \"התראות ותזכורות\" בהגדרות."
    Need.FULL_SCREEN -> "כדי שתזכורת \"מסך מלא\" או \"שעון מעורר\" תיפתח על כל המסך, גם כשהטלפון נעול, צריך לאשר זאת בהגדרות."
    Need.BATTERY -> "לא חובה. בחלק מהטלפונים, חיסכון בסוללה מעכב תזכורות. אפשר להחריג את האפליקציה מחיסכון בסוללה."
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

@Composable
fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit, detail: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
