package com.londkirs.mazkirut.ui.screens

import android.app.TimePickerDialog
import android.widget.TimePicker
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow\nimport androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.alarm.UserAlarm
import com.londkirs.mazkirut.alarm.UserAlarmStore
import java.util.Calendar

private val alarmDays = listOf(
    Calendar.SUNDAY to "א׳", Calendar.MONDAY to "ב׳", Calendar.TUESDAY to "ג׳",
    Calendar.WEDNESDAY to "ד׳", Calendar.THURSDAY to "ה׳", Calendar.FRIDAY to "ו׳",
    Calendar.SATURDAY to "ש׳",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlarmClocksScreen(contentPadding: androidx.compose.foundation.layout.PaddingValues) {
    val context = LocalContext.current
    var alarms by remember { mutableStateOf(UserAlarmStore.all(context)) }
    var hour by rememberSaveable { mutableIntStateOf(7) }
    var minute by rememberSaveable { mutableIntStateOf(0) }
    var label by rememberSaveable { mutableStateOf("") }
    val selectedDays = remember { mutableStateListOf<Int>() }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var status by remember { mutableStateOf<String?>(null) }

    fun persist(items: List<UserAlarm>) {
        UserAlarmStore.save(context, items)
        alarms = items
    }
    fun resetForm() {
        editingId = null
        hour = 7
        minute = 0
        label = ""
        selectedDays.clear()
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Icon(Icons.Outlined.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(if (editingId == null) "שעון מעורר חדש" else "עריכת שעון", style = MaterialTheme.typography.titleLarge)
                }
                Text("השעון מתוזמן ישירות מול Android. אין צורך לפתוח את אפליקציית השעון.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(context, { _: TimePicker, h: Int, m: Int -> hour = h; minute = m }, hour, minute, true).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("שעה: %02d:%02d".format(hour, minute), style = MaterialTheme.typography.titleMedium) }
                OutlinedTextField(label, { label = it }, Modifier.fillMaxWidth(), label = { Text("שם השעון") }, singleLine = true)
                Text("חזרה בימים", style = MaterialTheme.typography.titleSmall)
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    alarmDays.forEach { (day, short) ->
                        FilterChip(day in selectedDays, { if (day in selectedDays) selectedDays.remove(day) else selectedDays.add(day) }, label = { Text(short) })
                    }
                }
                Text("אם לא נבחר יום, השעון יצלצל פעם אחת במועד הבא.")
                Button(
                    onClick = {
                        val id = editingId ?: System.currentTimeMillis()
                        val item = UserAlarm(id, hour, minute, label.trim(), selectedDays.toSet(), true)
                        persist((alarms.filterNot { it.id == id } + item).sortedBy { it.hour * 60 + it.minute })
                        status = "השעון נשמר ותוזמן ב-Android."
                        resetForm()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (editingId == null) "שמירת שעון" else "שמירת שינויים") }
                if (editingId != null) OutlinedButton(onClick = { resetForm() }, modifier = Modifier.fillMaxWidth()) { Text("ביטול עריכה") }
            }
        }

        Text("השעונים שלי", style = MaterialTheme.typography.titleLarge)
        if (alarms.isEmpty()) {
            Text("עדיין לא הוגדרו שעונים. אפשר ליצור שעון חדש למעלה.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        alarms.forEach { alarm ->
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("%02d:%02d".format(alarm.hour, alarm.minute), style = MaterialTheme.typography.headlineMedium)
                            Text(alarm.label.ifBlank { "שעון מעורר" }, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                if (alarm.days.isEmpty()) "חד־פעמי" else alarmDays.filter { it.first in alarm.days }.joinToString(" · ") { it.second },
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = alarm.enabled, onCheckedChange = { enabled ->
                            persist(alarms.map { if (it.id == alarm.id) it.copy(enabled = enabled) else it })
                        })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            editingId = alarm.id
                            hour = alarm.hour
                            minute = alarm.minute
                            label = alarm.label
                            selectedDays.clear()
                            selectedDays.addAll(alarm.days)
                        }) { Text("עריכה") }
                        OutlinedButton(onClick = {
                            persist(alarms.filterNot { it.id == alarm.id })
                            if (editingId == alarm.id) resetForm()
                        }) { Text("מחיקה") }
                    }
                }
            }
        }
        status?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        Text(
            "הערה: השעונים נשמרים ומתוזמנים על ידי Android וימשיכו לפעול כשהאפליקציה סגורה. לאחר הפעלה מחדש של הטלפון הם יתוזמנו מחדש. עצירה כפויה של האפליקציה דרך הגדרות Android עשויה לעצור שעונים עד לפתיחתה מחדש.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
