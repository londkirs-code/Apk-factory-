package com.londkirs.mazkirut.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.Series
import com.londkirs.mazkirut.ui.components.PrioritySelector
import com.londkirs.mazkirut.ui.components.RadioRow
import com.londkirs.mazkirut.ui.components.RepeatEditor
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.toRule
import com.londkirs.mazkirut.util.withRule

/** Create or edit a repeating reminder ("תזכורת חוזרת"). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesEditorScreen(initial: Series, onSave: (Series) -> Unit, onClose: () -> Unit) {
    var title by remember { mutableStateOf(initial.title) }
    var note by remember { mutableStateOf(initial.note) }
    var priority by remember { mutableStateOf(initial.priority) }
    var alert by remember { mutableStateOf(AlertType.from(initial.alertType)) }
    var rule by remember { mutableStateOf(initial.toRule()) }
    var error by remember { mutableStateOf(false) }
    BackHandler(onBack = onClose)

    fun save() {
        if (title.isBlank()) { error = true; return }
        onSave(initial.copy(title = title, note = note, priority = priority, alertType = alert.name).withRule(rule))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (initial.id == 0L) "תזכורת חוזרת חדשה" else "תזכורת חוזרת") },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, contentDescription = "סגירה בלי שמירה") } },
                actions = { TextButton(onClick = ::save, modifier = Modifier.heightIn(min = 48.dp)) { Text("שמירה") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = title, onValueChange = { title = it; error = false },
                label = { Text("מה להזכיר") }, isError = error,
                supportingText = { if (error) Text("צריך לכתוב מה להזכיר") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("הערה") }, modifier = Modifier.fillMaxWidth())
            RepeatEditor(rule) { rule = it }
            Text("חשיבות", style = MaterialTheme.typography.labelLarge)
            PrioritySelector(priority) { priority = it }
            Text("סוג ההתראה", style = MaterialTheme.typography.labelLarge)
            Column(Modifier.selectableGroup()) {
                AlertType.entries.forEach { type ->
                    RadioRow(Format.alertName(type), selected = alert == type, onClick = { alert = type }, detail = Format.alertDescription(type))
                }
            }
            Button(onClick = ::save, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("שמירה") }
            Spacer(Modifier.height(24.dp))
        }
    }
}
