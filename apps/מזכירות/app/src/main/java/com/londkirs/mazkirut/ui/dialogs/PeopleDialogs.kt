package com.londkirs.mazkirut.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.Person
import com.londkirs.mazkirut.util.Format

/** One person, the busiest first (the list comes sorted by how often things were sent to them). */
@Composable
fun PersonPickerDialog(title: String, detail: String, people: List<Person>, onPick: (Person) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                people.forEach { p ->
                    Text(
                        p.name.ifBlank { p.email },
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onPick(p) }.padding(vertical = 10.dp),
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } },
    )
}

@Composable
fun PeopleMultiPickerDialog(title: String, people: List<Person>, initial: Set<String>, onDone: (List<Person>) -> Unit, onDismiss: () -> Unit) {
    var chosen by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                people.forEach { p ->
                    val on = p.uid in chosen
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            .toggleable(on, role = Role.Checkbox) { chosen = if (it) chosen + p.uid else chosen - p.uid },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = on, onCheckedChange = null)
                        Spacer(Modifier.width(8.dp))
                        Text(p.name.ifBlank { p.email })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = (chosen - initial).isNotEmpty(), onClick = { onDone(people.filter { it.uid in chosen && it.uid !in initial }) }) { Text("לשתף") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } },
    )
}

/** "הקפץ התראה": how loud. The receiver's own limit may lower it. */
@Composable
fun NudgeTypeDialog(person: Person, onPick: (AlertType) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("איזו התראה לשלוח ל${person.name.substringBefore(' ')}?") },
        text = {
            Column {
                listOf(AlertType.GENTLE, AlertType.NORMAL, AlertType.FULL_SCREEN, AlertType.ALARM).forEach { t ->
                    Column(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onPick(t) }.padding(vertical = 10.dp)) {
                        Text(Format.alertName(t), style = MaterialTheme.typography.titleMedium)
                        Text(Format.alertDescription(t), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    "כל אחד קובע אצלו עד כמה רועשות ההתראות שמגיעות מאחרים.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } },
    )
}
