package com.londkirs.mazkirut.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.util.HebrewCalendar
import com.londkirs.mazkirut.util.Recurrence
import com.londkirs.mazkirut.util.RepeatKind
import com.londkirs.mazkirut.util.RepeatRule
import java.time.LocalDate

private const val DAY_MS = 86_400_000L
private val dayLetters = listOf("א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ש׳")

/** Edits a repeat rule: how often, which days, at what times, until when. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RepeatEditor(rule: RepeatRule, onChange: (RepeatRule) -> Unit) {
    var addTime by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("כל כמה זמן", style = MaterialTheme.typography.labelLarge)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                RepeatKind.DAILY to "כל יום", RepeatKind.WEEKLY to "ימים בשבוע", RepeatKind.MONTHLY to "כל חודש",
                RepeatKind.YEARLY to "כל שנה", RepeatKind.HEBREW_YEARLY to "שנתי עברי",
            ).forEach { (kind, label) ->
                FilterChip(
                    selected = rule.kind == kind,
                    onClick = {
                        val today = LocalDate.ofEpochDay(rule.startDay)
                        val heb = HebrewCalendar.fromGregorian(today)
                        onChange(
                            rule.copy(
                                kind = kind,
                                daysMask = if (kind == RepeatKind.WEEKLY && rule.daysMask == 0) RepeatRule.bit(today.dayOfWeek) else rule.daysMask,
                                dayOfMonth = today.dayOfMonth, month = today.monthValue,
                                hebrewMonth = heb.month, hebrewDay = heb.day,
                            )
                        )
                    },
                    label = { Text(label) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }

        when (rule.kind) {
            RepeatKind.WEEKLY -> FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0..6).forEach { d ->
                    val on = rule.daysMask and (1 shl d) != 0
                    FilterChip(
                        selected = on,
                        onClick = { onChange(rule.copy(daysMask = rule.daysMask xor (1 shl d))) },
                        label = { Text(dayLetters[d]) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            RepeatKind.MONTHLY -> Stepper("ביום בחודש", rule.dayOfMonth, 1..31) { onChange(rule.copy(dayOfMonth = it)) }
            RepeatKind.YEARLY -> Text(
                "בכל שנה ב־${rule.dayOfMonth}/${rule.month} (לפי היום שנבחר בהתחלה)",
                style = MaterialTheme.typography.bodyMedium,
            )
            RepeatKind.HEBREW_YEARLY -> Text(
                "בכל שנה ב־${HebrewCalendar.gematria(rule.hebrewDay)} ב${HebrewCalendar.monthNameGeneric(rule.hebrewMonth)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            RepeatKind.DAILY -> Unit
        }
        if (rule.kind == RepeatKind.DAILY || rule.kind == RepeatKind.WEEKLY || rule.kind == RepeatKind.MONTHLY) {
            val unit = when (rule.kind) { RepeatKind.DAILY -> "ימים"; RepeatKind.WEEKLY -> "שבועות"; else -> "חודשים" }
            Stepper("כל כמה $unit", rule.interval, 1..30) { onChange(rule.copy(interval = it)) }
        }

        Text("בשעות", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rule.times.sorted().forEach { t ->
                InputChip(
                    selected = false,
                    onClick = { if (rule.times.size > 1) onChange(rule.copy(times = rule.times - t)) },
                    label = { Text("%02d:%02d".format(t / 60, t % 60)) },
                    trailingIcon = if (rule.times.size > 1) ({ Icon(Icons.Outlined.Close, contentDescription = "הסרת השעה") }) else null,
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
            OutlinedButton(onClick = { addTime = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Text("שעה")
            }
        }

        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .toggleable(rule.skipShabbat, role = Role.Switch) { onChange(rule.copy(skipShabbat = it)) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("לא בשבת", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(checked = rule.skipShabbat, onCheckedChange = null)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { pickEnd = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                Text(rule.endDay?.let { LocalDate.ofEpochDay(it).let { d -> "עד ${d.dayOfMonth}/${d.monthValue}/${d.year}" } } ?: "בלי תאריך סיום")
            }
            if (rule.endDay != null) {
                IconButton(onClick = { onChange(rule.copy(endDay = null)) }) { Icon(Icons.Outlined.Close, contentDescription = "בלי תאריך סיום") }
            }
        }

        Text(
            Recurrence.describe(rule),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }

    if (addTime) {
        TimePickDialog("הוספת שעה", rule.times.maxOrNull()?.plus(60)?.coerceAtMost(23 * 60) ?: 8 * 60,
            onPick = { onChange(rule.copy(times = (rule.times + it).distinct())); addTime = false },
            onDismiss = { addTime = false })
    }
    if (pickEnd) {
        val state = rememberDatePickerState(initialSelectedDateMillis = (rule.endDay ?: (rule.startDay + 30)) * DAY_MS)
        DatePickerDialog(
            onDismissRequest = { pickEnd = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(rule.copy(endDay = Math.floorDiv(it, DAY_MS))) }
                    pickEnd = false
                }) { Text("אישור") }
            },
            dismissButton = { TextButton(onClick = { pickEnd = false }) { Text("ביטול") } },
        ) { DatePicker(state = state) }
    }
}

@Composable
private fun Stepper(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        TextButton(
            onClick = { if (value > range.first) onChange(value - 1) },
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "פחות" },
        ) { Text("−") }
        Text("$value", style = MaterialTheme.typography.titleMedium)
        TextButton(
            onClick = { if (value < range.last) onChange(value + 1) },
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "יותר" },
        ) { Text("+") }
    }
}
