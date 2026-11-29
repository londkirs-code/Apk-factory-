package com.londkirs.mazkirut.ui.dialogs

import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

/** Create, rename and delete lists. */
@Composable
fun ListsDialog(
    lists: List<TaskList>,
    tasks: List<Task>,
    onAdd: (String) -> Unit,
    onRename: (TaskList, String) -> Unit,
    onDelete: (TaskList) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<TaskList?>(null) }
    var deleting by remember { mutableStateOf<TaskList?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("רשימות") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (lists.isEmpty()) {
                    Text(
                        "עדיין אין רשימות. רשימה עוזרת לסדר משימות יחד, למשל \"קניות\" או \"בית\".",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                lists.forEach { list ->
                    val open = tasks.count { it.listId == list.id && !it.done }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(list.name, style = MaterialTheme.typography.bodyLarge)
                            Text("$open פתוחות", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { renaming = list }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "שינוי שם הרשימה ${list.name}")
                        }
                        IconButton(onClick = { deleting = list }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "מחיקת הרשימה ${list.name}")
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("רשימה חדשה") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (newName.isNotBlank()) { onAdd(newName); newName = "" }
                        }),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { onAdd(newName); newName = "" },
                        enabled = newName.isNotBlank(),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "הוספת הרשימה")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("סיום") } },
    )

    renaming?.let { list ->
        var name by remember(list.id) { mutableStateOf(list.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("שינוי שם") },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("שם הרשימה") })
            },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = { onRename(list, name); renaming = null }) { Text("שמירה") }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("ביטול") } },
        )
    }

    deleting?.let { list ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("למחוק את \"${list.name}\"?") },
            text = { Text("המשימות שברשימה לא יימחקו. הן יעברו ל\"בלי רשימה\".") },
            confirmButton = {
                TextButton(onClick = { onDelete(list); deleting = null }) {
                    Text("מחיקה", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("ביטול") } },
        )
    }
}
