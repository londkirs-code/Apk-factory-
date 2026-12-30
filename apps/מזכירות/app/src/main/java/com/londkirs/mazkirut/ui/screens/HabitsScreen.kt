package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.HabitFrequency
import com.londkirs.mazkirut.data.model.HabitLog
import com.londkirs.mazkirut.data.model.Track
import com.londkirs.mazkirut.data.repository.PathTemplate
import com.londkirs.mazkirut.data.repository.PathTemplates
import com.londkirs.mazkirut.ui.components.EmptyState
import com.londkirs.mazkirut.ui.components.RadioRow
import com.londkirs.mazkirut.ui.components.SectionHeader
import com.londkirs.mazkirut.ui.components.TimePickDialog
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.HabitDay
import com.londkirs.mazkirut.util.HabitLogic
import com.londkirs.mazkirut.util.RepeatRule
import java.time.LocalDate

/** "הרגלים": today's habits, grouped by goal path, with streaks. */
@Composable
fun HabitsScreen(
    habits: List<Habit>,
    tracks: List<Track>,
    logs: List<HabitLog>,
    today: LocalDate,
    onMark: (Habit, String?) -> Unit,
    onSaveHabit: (Habit) -> Unit,
    onDeleteHabit: (Habit) -> Unit,
    onSaveTrack: (Track) -> Unit,
    onDeleteTrack: (Track) -> Unit,
    onTemplate: (PathTemplate) -> Unit,
    contentPadding: PaddingValues,
) {
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var editingTrack by remember { mutableStateOf<Track?>(null) }
    var templates by remember { mutableStateOf(false) }
    val byHabit = logs.groupBy { it.habitId }.mapValues { (_, l) -> l.associate { it.day to it.status } }
    val todays = habits.filter { HabitLogic.isScheduled(it, today) }
    val doneToday = todays.count { byHabit[it.id]?.get(today.toEpochDay()) == HabitLogic.DONE }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item(key = "summary") {
            Text(
                when {
                    todays.isEmpty() -> "אין הרגלים להיום. יום חופשי."
                    doneToday == todays.size -> "הכל בוצע היום. כל הכבוד."
                    else -> "היום: $doneToday מתוך ${todays.size}"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
        if (habits.isEmpty() && tracks.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    Icons.Outlined.Spa, "מתחילים במסלול",
                    "מטרה אחת שחשובה לך, ובשבילה צעד קטן שאפשר לעשות כל יום. לא צריך להספיק הכל, רק לחזור.",
                )
            }
        }
        tracks.forEach { track ->
            val list = habits.filter { it.trackId == track.id }
            item(key = "t-${track.id}") {
                TrackHeader(track, list.size, onEdit = { editingTrack = track }, onAddHabit = { editingHabit = Habit(title = "", trackId = track.id, timeMinutes = 8 * 60) }, onDelete = { onDeleteTrack(track) })
            }
            items(list, key = { "h-${it.id}" }) { h ->
                HabitRow(h, byHabit[h.id].orEmpty(), today, onMark, onEdit = { editingHabit = h })
            }
        }
        val loose = habits.filter { h -> h.trackId == null || tracks.none { it.id == h.trackId } }
        if (loose.isNotEmpty()) {
            item(key = "loose") { SectionHeader(if (tracks.isEmpty()) "ההרגלים שלי" else "הרגלים בלי מסלול") }
            items(loose, key = { "h-${it.id}" }) { h ->
                HabitRow(h, byHabit[h.id].orEmpty(), today, onMark, onEdit = { editingHabit = h })
            }
        }
        item(key = "actions") {
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { editingHabit = Habit(title = "", timeMinutes = 8 * 60) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("הרגל חדש")
                }
                OutlinedButton(onClick = { editingTrack = Track(title = "") }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("מסלול חדש: מטרה ו\"למה\"")
                }
                OutlinedButton(onClick = { templates = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("מסלולים מוכנים")
                }
            }
        }
    }

    editingHabit?.let { h ->
        HabitEditorDialog(h, tracks, onSave = { onSaveHabit(it); editingHabit = null }, onDelete = if (h.id != 0L) ({ onDeleteHabit(h); editingHabit = null }) else null, onDismiss = { editingHabit = null })
    }
    editingTrack?.let { t ->
        TrackEditorDialog(t, onSave = { onSaveTrack(it); editingTrack = null }, onDismiss = { editingTrack = null })
    }
    if (templates) {
        AlertDialog(
            onDismissRequest = { templates = false },
            title = { Text("מסלולים מוכנים") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("בוחרים אחד, וכל הצעדים נכנסים. אחר כך אפשר לשנות שעה, למחוק או להוסיף.", style = MaterialTheme.typography.bodyMedium)
                    PathTemplates.all.forEach { t ->
                        Card(onClick = { onTemplate(t); templates = false }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp)) {
                                Text("${t.emoji} ${t.title}", style = MaterialTheme.typography.titleMedium)
                                Text(t.habits.joinToString(" · ") { it.title }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { templates = false }) { Text("סגירה") } },
        )
    }
}

@Composable
private fun TrackHeader(track: Track, count: Int, onEdit: () -> Unit, onAddHabit: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            if (track.why.isNotBlank()) Text("למה: ${track.why}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onAddHabit) { Icon(Icons.Outlined.Add, contentDescription = "צעד חדש במסלול ${track.title}") }
        Box {
            IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = "פעולות למסלול ${track.title}") }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem(text = { Text("עריכת מסלול") }, onClick = { menu = false; onEdit() })
                DropdownMenuItem(text = { Text("מחיקת המסלול (ההרגלים נשארים)") }, onClick = { menu = false; onDelete() })
            }
        }
    }
}

@Composable
private fun HabitRow(h: Habit, logs: Map<Long, String>, today: LocalDate, onMark: (Habit, String?) -> Unit, onEdit: () -> Unit) {
    val status = logs[today.toEpochDay()]
    val scheduled = HabitLogic.isScheduled(h, today)
    val streak = HabitLogic.streak(h, logs, today)
    val colors = MaterialTheme.colorScheme
    var askSkip by remember { mutableStateOf(false) }
    Card(
        onClick = onEdit,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledIconToggleButton(
                checked = status == HabitLogic.DONE,
                onCheckedChange = { on -> onMark(h, if (on) HabitLogic.DONE else null) },
                enabled = scheduled,
                modifier = Modifier.size(48.dp).semantics {
                    contentDescription = "עשיתי: ${h.title}"
                    stateDescription = if (status == HabitLogic.DONE) "בוצע היום" else "עוד לא היום"
                },
            ) { Icon(Icons.Outlined.Check, contentDescription = null) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(listOf(h.emoji, h.title).filter { it.isNotBlank() }.joinToString(" "), style = MaterialTheme.typography.bodyLarge)
                Text(
                    buildString {
                        append(HabitLogic.describe(h))
                        if (streak > 0) append(" · 🔥 $streak ימים ברצף")
                        if (status == HabitLogic.SKIP) append(" · היום: לא היום")
                        if (!scheduled) append(" · לא היום בתוכנית")
                    },
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                )
                WeekDots(HabitLogic.recent(h, logs, today))
            }
            if (scheduled && status == null) {
                TextButton(onClick = { askSkip = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לא היום") }
            }
        }
    }
    if (askSkip) {
        val ok = HabitLogic.skipAvailable(logs, today)
        AlertDialog(
            onDismissRequest = { askSkip = false },
            title = { Text("לא היום?") },
            text = { Text(if (ok) "\"לא היום\" פעם בשבוע לא שובר את הרצף." else "הדילוג של השבוע כבר נוצל: \"לא היום\" יתחיל את הרצף מחדש.") },
            confirmButton = { TextButton(onClick = { onMark(h, HabitLogic.SKIP); askSkip = false }) { Text("לא היום") } },
            dismissButton = { TextButton(onClick = { askSkip = false }) { Text("ביטול") } },
        )
    }
}

@Composable
private fun WeekDots(days: List<HabitDay>) {
    val colors = MaterialTheme.colorScheme
    val label = days.joinToString(", ") {
        when (it) { HabitDay.DONE -> "בוצע"; HabitDay.SKIPPED -> "דילוג"; HabitDay.MISSED -> "לא בוצע"; HabitDay.PENDING -> "היום"; HabitDay.OFF -> "לא בתוכנית" }
    }
    Row(Modifier.padding(top = 4.dp).semantics { contentDescription = "השבוע: $label" }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        days.forEach { d ->
            val c = when (d) {
                HabitDay.DONE -> colors.primary
                HabitDay.SKIPPED -> colors.secondary
                HabitDay.MISSED -> colors.outlineVariant
                HabitDay.PENDING -> colors.primaryContainer
                HabitDay.OFF -> Color.Transparent
            }
            Box(Modifier.size(10.dp).background(c, CircleShape))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitEditorDialog(initial: Habit, tracks: List<Track>, onSave: (Habit) -> Unit, onDelete: (() -> Unit)?, onDismiss: () -> Unit) {
    var h by remember { mutableStateOf(initial) }
    var pickTime by remember { mutableStateOf<String?>(null) }
    val freq = HabitLogic.frequency(h)
    val days = listOf("א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ש׳")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "הרגל חדש" else "עריכת הרגל") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(h.title, { h = h.copy(title = it) }, label = { Text("מה ההרגל") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(h.emoji, { h = h.copy(emoji = it.take(4)) }, label = { Text("סמל (לא חובה)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("כמה פעמים", style = MaterialTheme.typography.labelLarge)
                Column(Modifier.selectableGroup()) {
                    RadioRow("כל יום", freq == HabitFrequency.DAILY, { h = h.copy(frequency = HabitFrequency.DAILY.name) })
                    RadioRow("ימים נבחרים", freq == HabitFrequency.DAYS, {
                        h = h.copy(frequency = HabitFrequency.DAYS.name, daysMask = if (h.daysMask == 0) RepeatRule.bit(LocalDate.now().dayOfWeek) else h.daysMask)
                    })
                    RadioRow("מדי פעם", freq == HabitFrequency.RANDOM, { h = h.copy(frequency = HabitFrequency.RANDOM.name) },
                        detail = "פעם ביום, בשעה אקראית בחלון. טוב לדברים שכדאי שיפתיעו (חיבוק, מחמאה).")
                }
                if (freq == HabitFrequency.DAYS) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (0..6).forEach { d ->
                            FilterChip(h.daysMask and (1 shl d) != 0, { h = h.copy(daysMask = h.daysMask xor (1 shl d)) }, label = { Text(days[d]) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                }
                if (freq == HabitFrequency.RANDOM) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton({ pickTime = "from" }, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("בין ${Format.time(h.windowStart)}") }
                        OutlinedButton({ pickTime = "to" }, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("ל־${Format.time(h.windowEnd)}") }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton({ pickTime = "at" }, Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(h.timeMinutes?.let { "תזכורת ב־${Format.time(it)}" } ?: "בלי תזכורת")
                        }
                        if (h.timeMinutes != null) TextButton({ h = h.copy(timeMinutes = null) }, Modifier.heightIn(min = 48.dp)) { Text("בלי") }
                    }
                }
                if (freq == HabitFrequency.RANDOM || h.timeMinutes != null) {
                    val card = h.alertType == com.londkirs.mazkirut.data.model.AlertType.FULL_SCREEN.name
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                            card, role = androidx.compose.ui.semantics.Role.Switch,
                            onValueChange = { on ->
                                h = h.copy(alertType = (if (on) com.londkirs.mazkirut.data.model.AlertType.FULL_SCREEN else com.londkirs.mazkirut.data.model.AlertType.NORMAL).name)
                            },
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("כרטיס קופץ עם מנגינה עדינה")
                            Text("במקום התראה רגילה: כרטיס קטן על המסך", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        androidx.compose.material3.Switch(checked = card, onCheckedChange = null)
                    }
                }
                if (tracks.isNotEmpty()) {
                    Text("מסלול", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(h.trackId == null, { h = h.copy(trackId = null) }, label = { Text("בלי") }, modifier = Modifier.heightIn(min = 48.dp))
                        tracks.forEach { t ->
                            FilterChip(h.trackId == t.id, { h = h.copy(trackId = t.id) }, label = { Text(t.title) }, modifier = Modifier.heightIn(min = 48.dp))
                        }
                    }
                }
                if (onDelete != null) TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) { Text("מחיקת ההרגל", color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(enabled = h.title.isNotBlank(), onClick = { onSave(h) }) { Text("שמירה") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } },
    )
    when (pickTime) {
        "at" -> TimePickDialog("שעת התזכורת", h.timeMinutes ?: 480, { h = h.copy(timeMinutes = it); pickTime = null }, { pickTime = null })
        "from" -> TimePickDialog("מתחילת", h.windowStart, { h = h.copy(windowStart = it); pickTime = null }, { pickTime = null })
        "to" -> TimePickDialog("עד", h.windowEnd, { h = h.copy(windowEnd = it); pickTime = null }, { pickTime = null })
    }
}

@Composable
private fun TrackEditorDialog(initial: Track, onSave: (Track) -> Unit, onDismiss: () -> Unit) {
    var t by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "מסלול חדש" else "עריכת מסלול") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(t.title, { t = t.copy(title = it) }, label = { Text("מה המטרה?") }, placeholder = { Text("להיות בכושר") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(t.why, { t = t.copy(why = it) }, label = { Text("למה זה חשוב לך?") }, placeholder = { Text("לשחק עם הילדים בלי להתנשף") }, modifier = Modifier.fillMaxWidth())
                Text("ה\"למה\" יעזור ביום שקשה לחזור.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { TextButton(enabled = t.title.isNotBlank(), onClick = { onSave(t) }) { Text("שמירה") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } },
    )
}
