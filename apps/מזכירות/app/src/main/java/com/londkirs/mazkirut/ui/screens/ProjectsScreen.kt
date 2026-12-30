package com.londkirs.mazkirut.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.Project
import com.londkirs.mazkirut.data.model.ProjectStatus
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.ui.components.EmptyState
import com.londkirs.mazkirut.ui.components.checklistKeyboardActions
import com.londkirs.mazkirut.ui.components.submitOnEnter
import com.londkirs.mazkirut.ui.components.updateChecklistInput
import com.londkirs.mazkirut.ui.components.SectionHeader

/** "פרויקטים": big goals, one step at a time. */
@Composable
fun ProjectsScreen(
    projects: List<Project>,
    tasks: List<Task>,
    onSave: (Project) -> Unit,
    onDelete: (Project) -> Unit,
    onAddStep: (Long, String, Int) -> Unit,
    onMoveStep: (List<Task>, Task, Int) -> Unit,
    onToggleStep: (Task, Boolean) -> Unit,
    onOpenStep: (Task) -> Unit,
    onFocus: (Task) -> Unit,
    contentPadding: PaddingValues,
) {
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<Project?>(null) }
    BackHandler(enabled = openId != null) { openId = null }
    val open = projects.firstOrNull { it.id == openId }

    if (open == null) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
            if (projects.isEmpty()) {
                item(key = "empty") {
                    EmptyState(Icons.Outlined.Landscape, "עוד אין פרויקטים", "דבר שיש בו כמה שלבים, כמו \"לשפץ את המטבח\". מתחילים בשלב אחד קטן.")
                }
            }
            items(projects, key = { it.id }) { p ->
                val steps = tasks.filter { it.projectId == p.id }
                val done = steps.count { it.done }
                val next = steps.filter { !it.done }.minByOrNull { it.stepOrder ?: 0 }
                Card(
                    onClick = { openId = p.id },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(p.title, style = MaterialTheme.typography.titleMedium)
                        if (p.goal.isNotBlank()) Text("המטרה: ${p.goal}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            when {
                                p.status == ProjectStatus.DONE.name -> "הושלם"
                                steps.isEmpty() -> "אין שלבים עדיין"
                                else -> "$done מתוך ${steps.size} שלבים" + (next?.let { " · הצעד הבא: ${it.title}" } ?: "")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (steps.isNotEmpty()) LinearProgressIndicator(progress = { done.toFloat() / steps.size }, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            item(key = "new") {
                OutlinedButton(onClick = { editing = Project(title = "") }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 56.dp)) {
                    Text("פרויקט חדש")
                }
            }
        }
    } else {
        ProjectDetail(open, tasks.filter { it.projectId == open.id }.sortedBy { it.stepOrder ?: 0 },
            onEdit = { editing = open }, onAddStep = onAddStep, onMoveStep = onMoveStep, onToggleStep = onToggleStep,
            onOpenStep = onOpenStep, onFocus = onFocus,
            onComplete = { onSave(open.copy(status = ProjectStatus.DONE.name, doneAt = System.currentTimeMillis())) },
            onArchive = { onSave(open.copy(status = ProjectStatus.ARCHIVED.name)); openId = null },
            onDelete = { onDelete(open); openId = null },
            contentPadding = contentPadding)
    }

    editing?.let { p ->
        var title by remember(p.id) { mutableStateOf(p.title) }
        var goal by remember(p.id) { mutableStateOf(p.goal) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (p.id == 0L) "פרויקט חדש" else "עריכת הפרויקט") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("מה הפרויקט") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(goal, { goal = it }, label = { Text("איך ייראה \"גמרנו\" (לא חובה)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = { TextButton(enabled = title.isNotBlank(), onClick = { onSave(p.copy(title = title, goal = goal)); editing = null }) { Text("שמירה") } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("ביטול") } },
        )
    }
}

@Composable
private fun ProjectDetail(
    p: Project, steps: List<Task>,
    onEdit: () -> Unit, onAddStep: (Long, String, Int) -> Unit, onMoveStep: (List<Task>, Task, Int) -> Unit,
    onToggleStep: (Task, Boolean) -> Unit, onOpenStep: (Task) -> Unit, onFocus: (Task) -> Unit,
    onComplete: () -> Unit, onArchive: () -> Unit, onDelete: () -> Unit, contentPadding: PaddingValues,
) {
    var newStep by rememberSaveable(p.id) { mutableStateOf("") }
    fun submitStep() {
        if (newStep.isBlank()) return
        onAddStep(p.id, newStep, steps.size)
        newStep = ""
    }
    var confirmDelete by remember { mutableStateOf(false) }
    val next = steps.firstOrNull { !it.done }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item(key = "head") {
            Column(Modifier.padding(vertical = 8.dp)) {
                Text(p.title, style = MaterialTheme.typography.headlineSmall)
                if (p.goal.isNotBlank()) Text("המטרה: ${p.goal}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                next?.let {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("הצעד הבא", style = MaterialTheme.typography.labelLarge)
                            Text(it.title, style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { onFocus(it) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("אווירת עבודה · 25 דק'") }
                                TextButton(onClick = { onToggleStep(it, true) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("השלב בוצע") }
                            }
                        }
                    }
                }
            }
        }
        item(key = "h") { SectionHeader("שלבים · ${steps.count { it.done }}/${steps.size}") }
        items(steps, key = { it.id }) { s ->
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(s.done, { onToggleStep(s, it) }, modifier = Modifier.semantics { contentDescription = "שלב בוצע: ${s.title}" })
                TextButton(onClick = { onOpenStep(s) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(s.title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.fillMaxWidth())
                }
                IconButton(onClick = { onMoveStep(steps, s, -1) }) { Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = "להזיז למעלה: ${s.title}") }
                IconButton(onClick = { onMoveStep(steps, s, 1) }) { Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = "להזיז למטה: ${s.title}") }
            }
        }
        item(key = "add") {
            OutlinedTextField(
                value = newStep,
                onValueChange = { updateChecklistInput(it, { value -> newStep = value }, ::submitStep) },
                label = { Text("להוסיף שלב (אנטר)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = checklistKeyboardActions(::submitStep),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).submitOnEnter(::submitStep),
            )
            com.londkirs.mazkirut.ui.components.PlanWithAi(p, steps.size)
        }
        item(key = "actions") {
            Column(Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("עריכת הפרויקט") }
                if (p.status != ProjectStatus.DONE.name) OutlinedButton(onClick = onComplete, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("הפרויקט הושלם") }
                OutlinedButton(onClick = onArchive, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("לארכיון") }
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text("מחיקת הפרויקט", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("למחוק את הפרויקט?") },
            text = { Text("הפרויקט וכל השלבים שלו יימחקו לצמיתות, גם התזכורות שלהם.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) { Text("מחיקה", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("ביטול") } },
        )
    }
}
