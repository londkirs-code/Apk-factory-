package com.londkirs.mazkirut.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.ai.AiException
import com.londkirs.mazkirut.ai.Gemini
import com.londkirs.mazkirut.ai.PlannedStep
import com.londkirs.mazkirut.ai.ProjectPlanner
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.Project
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.util.Format
import kotlinx.coroutines.launch

/** "לתכנן עם Gemini": questions, answers, a plan to look at, then the steps are added. */
@Composable
fun PlanWithAi(project: Project, existingSteps: Int) {
    val context = LocalContext.current
    val app = context.app
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var questions by remember { mutableStateOf<List<String>?>(null) }
    val answers = remember { mutableStateListOf<String>() }
    var plan by remember { mutableStateOf<List<PlannedStep>?>(null) }

    if (!Gemini.hasKey(context)) {
        Text("עם מפתח Gemini (הגדרות ← דיבור ו-Gemini) אפשר לתכנן את השלבים יחד.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    OutlinedButton(onClick = {
        open = true; error = null; plan = null; busy = true
        scope.launch {
            try {
                val q = ProjectPlanner.questions(context, project.title, project.goal)
                questions = q; answers.clear(); answers.addAll(q.map { "" })
            } catch (e: AiException) { error = e.message } catch (e: Exception) { error = "Gemini לא ענה כמו שצריך" }
            busy = false
        }
    }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("🧭 לתכנן את השלבים עם Gemini") }

    if (!open) return
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(if (plan != null) "התוכנית" else "כמה שאלות קצרות") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                val p = plan
                if (p != null) {
                    p.forEachIndexed { i, s ->
                        val due = listOfNotNull(s.dueDate?.let { Format.date(it) }, s.dueTime?.let { Format.time(it) }).joinToString(" ")
                        Text("${i + 1}. ${s.title}" + if (due.isNotEmpty()) " · $due" else "", style = MaterialTheme.typography.bodyLarge)
                        if (s.details.isNotBlank()) Text(s.details, style = MaterialTheme.typography.bodySmall)
                    }
                } else {
                    questions?.forEachIndexed { i, q ->
                        OutlinedTextField(answers.getOrElse(i) { "" }, { v -> if (i < answers.size) answers[i] = v }, label = { Text(q) }, modifier = Modifier.fillMaxWidth())
                    }
                    if (questions?.isEmpty() == true) Text("אין שאלות. אפשר לבנות תוכנית.")
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            val p = plan
            if (p != null) {
                Button(onClick = {
                    app.scope.launch {
                        p.forEachIndexed { i, s ->
                            app.repository.save(
                                Task(
                                    title = s.title, note = s.details, projectId = project.id, stepOrder = existingSteps + i,
                                    dueDate = s.dueDate, dueTime = s.dueTime, reminderOn = s.dueTime != null,
                                    alertType = app.settings.value.defaultAlertType.name,
                                )
                            )
                        }
                    }
                    open = false
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text("להוסיף ${p.size} שלבים") }
            } else if (questions != null) {
                Button(onClick = {
                    busy = true; error = null
                    scope.launch {
                        try {
                            plan = ProjectPlanner.plan(context, project.title, project.goal, project.targetDay, questions.orEmpty().zip(answers))
                        } catch (e: AiException) { error = e.message } catch (e: Exception) { error = "Gemini לא ענה כמו שצריך" }
                        busy = false
                    }
                }, enabled = !busy, modifier = Modifier.heightIn(min = 48.dp)) { Text("לבנות תוכנית") }
            }
        },
        dismissButton = { TextButton(onClick = { open = false }) { Text("ביטול") } },
    )
}
