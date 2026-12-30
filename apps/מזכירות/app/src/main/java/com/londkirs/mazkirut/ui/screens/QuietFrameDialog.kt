package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.Priority
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.ui.components.TimePickDialog
import com.londkirs.mazkirut.util.Format
import java.time.LocalDateTime
import java.time.ZoneId

/** "צריך שקט?": plan protected time. Important reminders inside it can wait, or come before. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuietFrameDialog(
    tasks: List<Task>,
    onStart: (title: String, startMs: Long, endMs: Long) -> Unit,
    onRemindBefore: (Task, startMs: Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    var title by remember { mutableStateOf("") }
    var now by remember { mutableStateOf(true) }
    var startMinute by remember { mutableIntStateOf(LocalDateTime.now().let { (it.hour + 1) % 24 * 60 }) }
    var minutes by remember { mutableIntStateOf(60) }
    var pickStart by remember { mutableStateOf(false) }
    var handled by remember { mutableStateOf(setOf<Long>()) }
    val start = if (now) LocalDateTime.now() else LocalDateTime.now().toLocalDate().atTime(startMinute / 60, startMinute % 60)
        .let { if (it.isBefore(LocalDateTime.now())) it.plusDays(1) else it }
    val end = start.plusMinutes(minutes.toLong())
    val startMs = start.atZone(zone).toInstant().toEpochMilli()
    val endMs = end.atZone(zone).toInstant().toEpochMilli()
    val inside = tasks.filter { !it.done && it.priority >= Priority.IMPORTANT && it.remindAt != null && it.remindAt in startMs..endMs && it.id !in handled }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("מסגרת שקטה") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("בזמן הזה האפליקציה לא תשמיע שום צליל. בסוף תקבל סיכום אחד.", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(title, { title = it }, label = { Text("למשל: חתונה") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("מתי", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(now, { now = true }, label = { Text("עכשיו") }, modifier = Modifier.heightIn(min = 48.dp))
                    FilterChip(!now, { now = false; pickStart = true }, label = { Text(if (now) "בחר מועד…" else "ב־${Format.time(startMinute)}") }, modifier = Modifier.heightIn(min = 48.dp))
                }
                Text("לכמה זמן", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30, 60, 90, 120, 180).forEach { m ->
                        FilterChip(minutes == m, { minutes = m }, label = { Text(Format.duration(m)) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                Text("שקט עד ${Format.time(end.hour * 60 + end.minute)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                if (inside.isEmpty()) {
                    Text("אין משימות חשובות בזמן הזה. אפשר להיכנס לשקט.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text("אלה משימות חשובות שאמורות להזכיר לך בזמן הזה. יכולות לחכות?", style = MaterialTheme.typography.bodyMedium)
                    inside.forEach { t ->
                        Text(t.title, style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { handled = handled + t.id }, modifier = Modifier.heightIn(min = 48.dp)) { Text("יכולה לחכות") }
                            TextButton(onClick = { onRemindBefore(t, startMs); handled = handled + t.id }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לא, תזכיר לפני") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onStart(title.trim(), startMs, endMs) }) { Text(if (now) "התחל שקט" else "קבע") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } },
    )
    if (pickStart) TimePickDialog("מתי מתחיל השקט", startMinute, { startMinute = it; pickStart = false }, { pickStart = false })
}
