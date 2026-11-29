package com.londkirs.mazkirut.ui.screens

import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.ListKind
import com.londkirs.mazkirut.data.model.Priority
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList
import com.londkirs.mazkirut.ui.components.ChoiceField
import com.londkirs.mazkirut.ui.components.PrioritySelector
import com.londkirs.mazkirut.ui.components.RadioRow
import com.londkirs.mazkirut.util.Format
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.LocalTime

private const val DAY_MS = 86_400_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditor(
    initial: Task,
    lists: List<TaskList>,
    onSave: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    onClose: () -> Unit,
    /** Opens the repeating-reminder editor for this task (convert, or edit its series). */
    onRecurring: (Task) -> Unit = {},
    /** "מה קרה עם המשימה", oldest first. Empty for a new task. */
    history: List<com.londkirs.mazkirut.util.TaskHistory.Line> = emptyList(),
) {
    val isNew = initial.id == 0L
    var title by rememberSaveable { mutableStateOf(initial.title) }
    var note by rememberSaveable { mutableStateOf(initial.note) }
    var quantity by rememberSaveable { mutableStateOf(initial.quantity) }
    var emoji by rememberSaveable { mutableStateOf(initial.emoji) }
    var imagePath by rememberSaveable { mutableStateOf(initial.imagePath) }
    var actionTarget by rememberSaveable { mutableStateOf(initial.actionTarget.orEmpty()) }
    var listId by rememberSaveable { mutableStateOf(initial.listId) }
    var priority by rememberSaveable { mutableStateOf(initial.priority) }
    var dueDate by rememberSaveable { mutableStateOf(initial.dueDate) }
    var dueTime by rememberSaveable { mutableStateOf(initial.dueTime) }
    var reminderOn by rememberSaveable { mutableStateOf(if (isNew) true else initial.reminderOn) }
    var before by rememberSaveable { mutableStateOf(initial.remindBeforeMin) }
    var alert by rememberSaveable { mutableStateOf(AlertType.from(initial.alertType)) }
    var titleError by rememberSaveable { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }

    BackHandler(onBack = onClose)
    LaunchedEffect(Unit) { if (isNew) focus.requestFocus() }

    fun save() {
        if (title.isBlank()) {
            titleError = true
            return
        }
        onSave(
            initial.copy(
                title = title, note = note, listId = listId, priority = priority, quantity = quantity.trim(),
                emoji = emoji.trim(), imagePath = imagePath, actionTarget = actionTarget.trim().ifEmpty { null },
                dueDate = dueDate, dueTime = dueTime,
                reminderOn = reminderOn && dueDate != null && dueTime != null,
                remindBeforeMin = before, alertType = alert.name,
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isNew) "משימה חדשה" else "פרטים") },
                navigationIcon = {
                    IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, contentDescription = "סגירה בלי שמירה") }
                },
                actions = { TextButton(onClick = ::save, modifier = Modifier.heightIn(min = 48.dp)) { Text("שמירה") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; titleError = false },
                label = { Text("מה צריך לעשות?") },
                isError = titleError,
                supportingText = { if (titleError) Text("צריך לכתוב כותרת") },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it.take(4) },
                    label = { Text("סמל") },
                    placeholder = { Text(com.londkirs.mazkirut.util.TaskEmoji.guess(title).ifEmpty { "🙂" }) },
                    singleLine = true,
                    modifier = Modifier.width(96.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "ריק = סמל אוטומטי לפי המילים",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val action = com.londkirs.mazkirut.util.TaskActions.detect(title)
            if (action != null && action.kind in setOf(
                    com.londkirs.mazkirut.util.ActionKind.CALL, com.londkirs.mazkirut.util.ActionKind.SMS, com.londkirs.mazkirut.util.ActionKind.WHATSAPP,
                )
            ) {
                OutlinedTextField(
                    value = actionTarget,
                    onValueChange = { actionTarget = it },
                    label = { Text("מספר טלפון של ${action.target}") },
                    placeholder = { Text("ריק = בחירה מאנשי הקשר בלחיצה הראשונה") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            com.londkirs.mazkirut.ui.components.TaskImageEditor(imagePath) { imagePath = it }

            val isShopping = lists.firstOrNull { it.id == listId }?.listKind == ListKind.SHOPPING
            if (isShopping || quantity.isNotBlank()) {
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { quantity = it },
                    label = { Text("כמות") },
                    placeholder = { Text("למשל 2, או 1 ק״ג") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("הערה") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            val listOptions: List<Long?> = listOf<Long?>(null) + lists.map { it.id }
            ChoiceField(
                label = "רשימה",
                selected = listId?.takeIf { id -> lists.any { it.id == id } },
                options = listOptions,
                optionLabel = { id -> lists.firstOrNull { it.id == id }?.name ?: "בלי רשימה" },
                onSelect = { listId = it },
            )

            Text("חשיבות", style = MaterialTheme.typography.labelLarge)
            PrioritySelector(priority) { priority = it }

            Text("מתי", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                val today = LocalDate.now().toEpochDay()
                OutlinedButton(onClick = { dueDate = today }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("היום") }
                OutlinedButton(onClick = { dueDate = today + 1 }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("מחר") }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(dueDate?.let { Format.date(it) } ?: "בחירת תאריך")
                }
                if (dueDate != null) {
                    IconButton(onClick = { dueDate = null; dueTime = null }) {
                        Icon(Icons.Outlined.Close, contentDescription = "הסרת התאריך")
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { pickTime = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(dueTime?.let { Format.time(it) } ?: "בחירת שעה")
                }
                if (dueTime != null) {
                    IconButton(onClick = { dueTime = null }) {
                        Icon(Icons.Outlined.Close, contentDescription = "הסרת השעה")
                    }
                }
            }

            val canRemind = dueDate != null && dueTime != null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(value = reminderOn && canRemind, enabled = canRemind, role = Role.Switch, onValueChange = { reminderOn = it }),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("תזכורת", style = MaterialTheme.typography.bodyLarge)
                    if (!canRemind) {
                        Text(
                            "כדי לקבל תזכורת, בחרו תאריך ושעה",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Switch(checked = reminderOn && canRemind, onCheckedChange = null, enabled = canRemind)
            }

            if (reminderOn && canRemind) {
                ChoiceField(
                    label = "מתי להזכיר",
                    selected = before,
                    options = Format.remindBeforeOptions,
                    optionLabel = Format::remindBefore,
                    onSelect = { before = it },
                )
                Text("סוג ההתראה", style = MaterialTheme.typography.labelLarge)
                Column(Modifier.selectableGroup()) {
                    AlertType.entries.forEach { type ->
                        RadioRow(
                            label = Format.alertName(type),
                            detail = Format.alertDescription(type),
                            selected = alert == type,
                            onClick = { alert = type },
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    onRecurring(
                        initial.copy(
                            title = title, note = note, listId = listId, priority = priority,
                            dueDate = dueDate, dueTime = dueTime, alertType = alert.name,
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { Text(if (initial.seriesId != null) "עריכת התזכורת החוזרת" else "להפוך לתזכורת חוזרת") }

            if (!isNew && history.isNotEmpty()) TaskHistorySection(history)

            Button(onClick = ::save, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("שמירה") }
            if (!isNew) {
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("מחיקת המשימה", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }

    if (pickDate) {
        val state = rememberDatePickerState(
            initialSelectedDateMillis = (dueDate ?: LocalDate.now().toEpochDay()) * DAY_MS,
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dueDate = Math.floorDiv(it, DAY_MS) }
                    pickDate = false
                }) { Text("אישור") }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("ביטול") } },
        ) {
            DatePicker(state = state)
        }
    }

    if (pickTime) {
        val start = dueTime ?: (LocalTime.now().hour + 1).coerceAtMost(23) * 60
        val state = rememberTimePickerState(initialHour = start / 60, initialMinute = start % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickTime = false },
            title = { Text("בחירת שעה") },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    dueTime = state.hour * 60 + state.minute
                    if (dueDate == null) {
                        // A time without a date means the next occurrence of that time.
                        val now = LocalTime.now()
                        val picked = LocalTime.of(state.hour, state.minute)
                        dueDate = LocalDate.now().toEpochDay() + if (picked.isAfter(now)) 0 else 1
                    }
                    pickTime = false
                }) { Text("אישור") }
            },
            dismissButton = { TextButton(onClick = { pickTime = false }) { Text("ביטול") } },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("למחוק את המשימה?") },
            text = { Text("המשימה תימחק, וגם התזכורת שלה.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete(initial) }) {
                    Text("מחיקה", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("ביטול") } },
        )
    }
}

@Composable
private fun TaskHistorySection(lines: List<com.londkirs.mazkirut.util.TaskHistory.Line>) {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { open = !open }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(if (open) "להסתיר את מה שקרה עם המשימה" else "מה קרה עם המשימה (${lines.size})")
    }
    if (open) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Newest first: what happened last is what the user usually wants to see.
            lines.asReversed().forEach { line ->
                Row(verticalAlignment = Alignment.Top) {
                    Text(line.icon, modifier = Modifier.width(32.dp))
                    Column(Modifier.weight(1f)) {
                        Text(line.text, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            com.londkirs.mazkirut.util.TaskHistory.stamp(line.at),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
