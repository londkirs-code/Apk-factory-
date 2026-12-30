package com.londkirs.mazkirut.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.Series
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.ui.theme.MazkirutTheme
import com.londkirs.mazkirut.util.QuickParse
import com.londkirs.mazkirut.util.withRule
import com.londkirs.mazkirut.withHebrew
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/**
 * Opened from the home-screen widget: type, Enter, saved. The box stays open for the next one.
 * Understands "מחר 17:30", "כל יום ראשון" like the quick-add line in the app.
 */
class CaptureActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withHebrew())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MazkirutTheme(app.settings.value) {
                var text by remember { mutableStateOf("") }
                val saved = remember { mutableStateListOf<String>() }
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { focus.requestFocus() }
                fun submit() {
                    val line = text.trim()
                    if (line.isEmpty()) { finish(); return }
                    saved.add(save(line))
                    text = ""
                }
                AlertDialog(
                    onDismissRequest = { finish() },
                    title = { Text("מה צריך לזכור?") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = text, onValueChange = { text = it },
                                placeholder = { Text("למשל: להתקשר לרופא מחר 10:00") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { submit() }),
                                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                            )
                            if (saved.isNotEmpty()) {
                                Text(
                                    "נשמר ✓ " + saved.takeLast(3).joinToString(" · "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                                )
                            }
                            Text("Enter שומר, ואפשר להמשיך לכתוב את הבא", style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    confirmButton = { TextButton(onClick = { submit() }) { Text(if (text.isBlank()) "סיום" else "שמירה") } },
                    dismissButton = { TextButton(onClick = { finish() }) { Text("סגירה") } },
                )
            }
        }
    }

    /** Saves in the app scope, so closing the box right away does not lose it. Returns the title. */
    private fun save(line: String): String {
        val app = app
        val s = app.settings.value
        val now = LocalDateTime.now()
        val repeat = QuickParse.repeat(line, now)
        if (repeat != null) {
            app.scope.launch {
                app.repository.saveSeries(
                    Series(title = repeat.title, alertType = s.defaultAlertType.name, kind = repeat.rule.kind.name, startDay = repeat.rule.startDay)
                        .withRule(repeat.rule)
                )
            }
            return repeat.title
        }
        val p = QuickParse.task(line, now)
        app.scope.launch {
            app.repository.save(
                Task(
                    title = p.title, dueDate = p.dueDate, dueTime = p.dueTime, reminderOn = p.dueTime != null,
                    alertType = s.defaultAlertType.name, remindBeforeMin = s.defaultRemindBeforeMin,
                )
            )
        }
        return p.title
    }
}
