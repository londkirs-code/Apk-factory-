package com.londkirs.mazkirut.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.AlarmClock
import android.widget.TimePicker
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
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
import java.util.Calendar
import java.util.ArrayList

private val alarmDays = listOf(
    Calendar.SUNDAY to "א׳",
    Calendar.MONDAY to "ב׳",
    Calendar.TUESDAY to "ג׳",
    Calendar.WEDNESDAY to "ד׳",
    Calendar.THURSDAY to "ה׳",
    Calendar.FRIDAY to "ו׳",
    Calendar.SATURDAY to "ש׳",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlarmClocksScreen(contentPadding: androidx.compose.foundation.layout.PaddingValues) {
    val context = LocalContext.current
    var hour by rememberSaveable { mutableIntStateOf(7) }
    var minute by rememberSaveable { mutableIntStateOf(0) }
    var label by rememberSaveable { mutableStateOf("") }
    var vibrate by rememberSaveable { mutableStateOf(true) }
    val selectedDays = remember { mutableStateListOf<Int>() }
    var status by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    androidx.compose.material3.Icon(Icons.Outlined.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("שעון חדש", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    "השעון ייווצר באפליקציית השעון של המכשיר. משם מערכת Android תנהל את הצלצול.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(context, { _: TimePicker, h: Int, m: Int ->
                            hour = h
                            minute = m
                        }, hour, minute, true).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("שעה: %02d:%02d".format(hour, minute), style = MaterialTheme.typography.titleMedium)
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("שם השעון (לא חובה)") },
                    singleLine = true,
                )
                Text("חזרה בימים קבועים", style = MaterialTheme.typography.titleSmall)
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    alarmDays.forEach { (day, short) ->
                        FilterChip(
                            selected = day in selectedDays,
                            onClick = {
                                if (day in selectedDays) selectedDays.remove(day) else selectedDays.add(day)
                                status = null
                            },
                            label = { Text(short) },
                        )
                    }
                }
                FilterChip(
                    selected = vibrate,
                    onClick = { vibrate = !vibrate },
                    label = { Text(if (vibrate) "רטט מופעל" else "רטט כבוי") },
                )
                Button(
                    onClick = {
                        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                            putExtra(AlarmClock.EXTRA_HOUR, hour)
                            putExtra(AlarmClock.EXTRA_MINUTES, minute)
                            putExtra(AlarmClock.EXTRA_MESSAGE, label.trim().ifEmpty { "צועדים ביחד" })
                            putExtra(AlarmClock.EXTRA_VIBRATE, vibrate)
                            if (selectedDays.isNotEmpty()) {
                                putIntegerArrayListExtra(AlarmClock.EXTRA_DAYS, ArrayList(selectedDays.sorted()))
                            }
                        }
                        try {
                            context.startActivity(intent)
                            status = "הועברה בקשה לאפליקציית השעון. אשר שם את יצירת השעון ובחר צליל אם צריך."
                        } catch (_: ActivityNotFoundException) {
                            status = "לא נמצאה במכשיר אפליקציית שעון שתומכת ביצירת שעון דרך Android."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("יצירת שעון באפליקציית השעון")
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ניהול השעונים", style = MaterialTheme.typography.titleMedium)
                Text(
                    "כדי לראות את כל השעונים, להפעיל או לכבות אותם, לערוך או למחוק — נפתח את רשימת השעונים המקורית של המכשיר.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = {
                        try {
                            context.startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS))
                        } catch (_: ActivityNotFoundException) {
                            status = "לא נמצאה אפליקציית שעון שמאפשרת להציג את רשימת השעונים."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("פתיחת השעונים שלי")
                }
            }
        }
        status?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}
