package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.BlockKind
import com.londkirs.mazkirut.data.model.DayBlock
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.ui.components.SectionHeader
import com.londkirs.mazkirut.ui.components.TimePickDialog
import com.londkirs.mazkirut.util.DayAnswers
import com.londkirs.mazkirut.util.DayPlan
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.RepeatRule
import com.londkirs.mazkirut.util.Segment
import java.time.LocalDateTime

/** "סדר יום": the fixed parts of the day, free time, and tasks placed into the gaps. */
@Composable
fun ScheduleScreen(
    blocks: List<DayBlock>,
    tasks: List<Task>,
    now: LocalDateTime,
    onBuild: (DayAnswers) -> Unit,
    onSaveBlock: (DayBlock) -> Unit,
    onDeleteBlock: (DayBlock) -> Unit,
    onClear: () -> Unit,
    onPlace: (Task, Int) -> Unit,
    onOpenTask: (Task) -> Unit,
    contentPadding: PaddingValues,
) {
    var interview by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<DayBlock?>(null) }
    if (blocks.isEmpty() || interview) {
        Interview(onDone = { onBuild(it); interview = false }, onCancel = if (blocks.isNotEmpty()) ({ interview = false }) else null, contentPadding = contentPadding)
        return
    }
    val today = now.toLocalDate()
    val todayBlocks = DayPlan.blocksOn(blocks, RepeatRule.bit(today.dayOfWeek))
    val minute = now.hour * 60 + now.minute
    val timeline = DayPlan.timeline(todayBlocks)
    val timed = tasks.filter { !it.done && it.dueDate == today.toEpochDay() && it.dueTime != null }.sortedBy { it.dueTime }
    val loose = tasks.filter { !it.done && it.dueTime == null && (it.dueDate == null || it.dueDate <= today.toEpochDay()) && it.quantity.isEmpty() }
    val gaps = timeline.filterIsInstance<Segment.Free>()
    val taken = timed.map { it.dueTime!!..it.dueTime + 30 }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item(key = "now") {
            val current = todayBlocks.firstOrNull { minute in it.startMinute until it.endMinute }
            val next = todayBlocks.firstOrNull { it.startMinute > minute }
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        current?.let { "עכשיו: ${BlockKind.from(it.kind).emoji} ${it.title}, עד ${Format.time(it.endMinute)}" } ?: "עכשיו: זמן פנוי",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        next?.let { "הבא: ${it.title} בעוד ${Format.duration(it.startMinute - minute)}" } ?: "היום נגמר",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        item(key = "h-day") { SectionHeader("היום") }
        items(timeline, key = { "${it.start}-${it.end}-${(it as? Segment.Fixed)?.block?.id}" }) { seg ->
            when (seg) {
                is Segment.Fixed -> BlockRow(seg.block, isNow = minute in seg.start until seg.end) { editing = seg.block }
                is Segment.Free -> {
                    val inGap = timed.filter { it.dueTime!! in seg.start until seg.end }
                    FreeRow(seg, inGap, onOpenTask)
                }
            }
        }
        if (loose.isNotEmpty()) {
            item(key = "h-loose") {
                SectionHeader("משימות בלי שעה · ${loose.size}") {
                    TextButton(onClick = {
                        val starts = DayPlan.fit(gaps, loose.size, from = minute, taken = taken)
                        loose.zip(starts).forEach { (t, m) -> onPlace(t, m) }
                    }, modifier = Modifier.heightIn(min = 48.dp)) { Text("שבץ את כולן") }
                }
            }
            items(loose, key = { "l-${it.id}" }) { t ->
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(t.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        DayPlan.fit(gaps, 1, from = minute, taken = taken).firstOrNull()?.let { onPlace(t, it) }
                    }, modifier = Modifier.heightIn(min = 48.dp)) { Text("שבץ") }
                }
            }
            item(key = "hint") {
                Text(
                    "\"שבץ\" נותן למשימה שעה בזמן הפנוי הקרוב, עם תזכורת.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item(key = "manage") {
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { editing = DayBlock(title = "", startMinute = 12 * 60, endMinute = 13 * 60) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("להוסיף חלק קבוע ביום")
                }
                OutlinedButton(onClick = { interview = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("לבנות מחדש")
                }
            }
        }
    }
    editing?.let { b ->
        BlockEditor(b, onSave = { onSaveBlock(it); editing = null }, onDelete = if (b.id != 0L) ({ onDeleteBlock(b); editing = null }) else null, onDismiss = { editing = null })
    }
}

@Composable
private fun BlockRow(b: DayBlock, isNow: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        colors = CardDefaults.cardColors(containerColor = if (isNow) colors.primaryContainer else colors.surfaceContainer),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${Format.time(b.startMinute)}–${Format.time(b.endMinute)}", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Text("${BlockKind.from(b.kind).emoji} ${b.title}", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun FreeRow(seg: Segment.Free, tasks: List<Task>, onOpenTask: (Task) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
                "${Format.time(seg.start)}–${Format.time(seg.end)} · זמן פנוי (${Format.duration(seg.end - seg.start)})",
                style = MaterialTheme.typography.bodyMedium, color = colors.primary,
            )
            tasks.forEach { t ->
                TextButton(onClick = { onOpenTask(t) }, modifier = Modifier.heightIn(min = 44.dp)) {
                    Text("${Format.time(t.dueTime ?: 0)} · ${t.title}")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockEditor(initial: DayBlock, onSave: (DayBlock) -> Unit, onDelete: (() -> Unit)?, onDismiss: () -> Unit) {
    var b by remember { mutableStateOf(initial) }
    var pick by remember { mutableStateOf<String?>(null) }
    val days = listOf("א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ש׳")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "חלק קבוע ביום" else "עריכה") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(b.title, { b = b.copy(title = it) }, label = { Text("מה") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BlockKind.entries.forEach { k ->
                        FilterChip(b.kind == k.name, { b = b.copy(kind = k.name, title = b.title.ifBlank { k.label }) }, label = { Text("${k.emoji} ${k.label}") }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton({ pick = "from" }, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("מ־${Format.time(b.startMinute)}") }
                    OutlinedButton({ pick = "to" }, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("עד ${Format.time(b.endMinute)}") }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..6).forEach { d ->
                        FilterChip(b.daysMask and (1 shl d) != 0, { b = b.copy(daysMask = b.daysMask xor (1 shl d)) }, label = { Text(days[d]) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
                if (onDelete != null) TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) { Text("מחיקה", color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = { TextButton(enabled = b.title.isNotBlank() && b.endMinute > b.startMinute && b.daysMask != 0, onClick = { onSave(b) }) { Text("שמירה") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } },
    )
    when (pick) {
        "from" -> TimePickDialog("התחלה", b.startMinute, { b = b.copy(startMinute = it); pick = null }, { pick = null })
        "to" -> TimePickDialog("סוף", b.endMinute, { b = b.copy(endMinute = it); pick = null }, { pick = null })
    }
}

/** A few short questions, then a proposal to approve or redo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Interview(onDone: (DayAnswers) -> Unit, onCancel: (() -> Unit)?, contentPadding: PaddingValues) {
    var step by remember { mutableIntStateOf(0) }
    var a by remember { mutableStateOf(DayAnswers()) }
    var pick by remember { mutableStateOf<Pair<String, Int>?>(null) }
    val last = 7

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("🕐 סדר היום שלך", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        if (step == 0) Text("בוא נבנה יחד את סדר היום שלך. כמה שאלות קצרות, ואז הצעה.", style = MaterialTheme.typography.bodyLarge)
        @Composable
        fun TimeQ(q: String, value: Int, key: String) {
            Text(q, style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = { pick = key to value }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(Format.time(value), style = MaterialTheme.typography.titleLarge)
            }
        }
        when (step) {
            0 -> TimeQ("מתי אתה קם בדרך כלל?", a.wake, "wake")
            1 -> {
                Text("יש לך עבודה או לימודים מחוץ לבית?", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(a.worksOutside, { a = a.copy(worksOutside = true) }, label = { Text("כן") }, modifier = Modifier.heightIn(min = 48.dp))
                    FilterChip(!a.worksOutside, { a = a.copy(worksOutside = false) }, label = { Text("לא") }, modifier = Modifier.heightIn(min = 48.dp))
                }
                if (a.worksOutside) {
                    Text("באילו ימים?", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(a.workDays == RepeatRule.WEEKDAYS_SUN_THU, { a = a.copy(workDays = RepeatRule.WEEKDAYS_SUN_THU) }, label = { Text("א׳–ה׳") }, modifier = Modifier.heightIn(min = 48.dp))
                        FilterChip(a.workDays == 0b0111111, { a = a.copy(workDays = 0b0111111) }, label = { Text("א׳–ו׳") }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
            }
            2 -> if (a.worksOutside) TimeQ("מתי יוצאים מהבית?", a.leave, "leave") else Text("מעולה, נדלג על שאלות העבודה.", style = MaterialTheme.typography.bodyLarge)
            3 -> if (a.worksOutside) TimeQ("ומתי חוזרים הביתה?", a.back, "back") else Text("עוד כמה שאלות.", style = MaterialTheme.typography.bodyLarge)
            4 -> if (a.worksOutside) {
                Text("כמה זמן לוקחת הדרך?", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(10, 20, 30, 45, 60).forEach { m ->
                        FilterChip(a.commute == m, { a = a.copy(commute = m) }, label = { Text(Format.duration(m)) }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                }
            } else Text("כמעט סיימנו.", style = MaterialTheme.typography.bodyLarge)
            5 -> {
                Text("יש איסוף קבוע, למשל ילדים מהגן?", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(a.pickup == null, { a = a.copy(pickup = null) }, label = { Text("אין") }, modifier = Modifier.heightIn(min = 48.dp))
                    FilterChip(a.pickup != null, { pick = "pickup" to (a.pickup ?: 16 * 60) }, label = { Text(a.pickup?.let { "ב־${Format.time(it)}" } ?: "כן, בשעה…") }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }
            6 -> {
                Text("לשלב בסדר היום זמני תפילה?", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(a.prayers, { a = a.copy(prayers = true) }, label = { Text("כן") }, modifier = Modifier.heightIn(min = 48.dp))
                    FilterChip(!a.prayers, { a = a.copy(prayers = false) }, label = { Text("לא") }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }
            7 -> TimeQ("ואחרון: מתי היית רוצה להיות במיטה?", a.bed, "bed")
            else -> {
                Text("הנה ההצעה שלי. אפשר לאשר, או להתחיל מחדש.", style = MaterialTheme.typography.titleMedium)
                DayPlan.build(a).forEach { b ->
                    Text("${Format.time(b.startMinute)}–${Format.time(b.endMinute)}  ${BlockKind.from(b.kind).emoji} ${b.title}", style = MaterialTheme.typography.bodyLarge)
                }
                Button(onClick = { onDone(a) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("זה סדר היום שלי") }
                OutlinedButton(onClick = { step = 0 }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("להתחיל מחדש") }
            }
        }
        if (step <= last) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { step++ }, modifier = Modifier.weight(1f).heightIn(min = 56.dp)) { Text(if (step == last) "להציג הצעה" else "המשך") }
                if (step > 0) OutlinedButton(onClick = { step-- }, modifier = Modifier.heightIn(min = 56.dp)) { Text("חזרה") }
            }
        }
        if (onCancel != null) TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) { Text("ביטול") }
    }
    pick?.let { (key, value) ->
        TimePickDialog("בחירת שעה", value, { m ->
            a = when (key) {
                "wake" -> a.copy(wake = m)
                "leave" -> a.copy(leave = m)
                "back" -> a.copy(back = m)
                "pickup" -> a.copy(pickup = m)
                else -> a.copy(bed = m)
            }
            pick = null
        }, { pick = null })
    }
}
