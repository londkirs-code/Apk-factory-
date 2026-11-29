package com.londkirs.mazkirut.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.TaskEmoji
import com.londkirs.mazkirut.util.TaskTime
import java.time.LocalDateTime

/** A light checklist line: checkbox, text, and (for shopping) the amount. Tap = details, long press = actions. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChecklistRow(
    task: Task,
    now: LocalDateTime,
    onToggleDone: (Boolean) -> Unit,
    onOpen: () -> Unit,
    onActions: () -> Unit,
    modifier: Modifier = Modifier,
    onSaveTarget: (Task, String) -> Unit = { _, _ -> },
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .combinedClickable(
                onClick = onOpen,
                onClickLabel = "פרטים",
                onLongClick = onActions,
                onLongClickLabel = "פעולות",
            )
            .semantics {
                customActions = listOf(CustomAccessibilityAction("פעולות") { onActions(); true })
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = task.done,
            onCheckedChange = onToggleDone,
            modifier = Modifier.semantics {
                contentDescription = if (task.done) "בטל סימון: ${task.title}" else "סמן: ${task.title}"
            },
        )
        Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
            val emoji = task.emoji.ifEmpty { if (task.quantity.isEmpty()) TaskEmoji.guess(task.title) else "" }
            Text(
                listOf(emoji, task.title, if (task.imagePath != null) "📷" else "").filter { it.isNotEmpty() }.joinToString(" "),
                style = MaterialTheme.typography.bodyLarge,
                color = if (task.done) colors.onSurfaceVariant else colors.onSurface,
                textDecoration = if (task.done) TextDecoration.LineThrough else null,
            )
            val due = Format.dueLabel(task, now.toLocalDate())
            if (due.isNotEmpty() && !task.done) {
                val late = TaskTime.isOverdue(task, now)
                Text(
                    if (late) "באיחור · $due" else due,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (late) colors.error else colors.onSurfaceVariant,
                )
            }
            if (task.note.isNotBlank()) {
                Text(task.note, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, maxLines = 1)
            }
            if (!task.done) TaskActionChip(task, onSaveTarget)
        }
        if (task.quantity.isNotBlank()) {
            Surface(
                color = if (task.done) colors.surfaceVariant else colors.primaryContainer,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.padding(end = 12.dp),
            ) {
                Text(
                    "× ${task.quantity}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (task.done) colors.onSurfaceVariant else colors.onPrimaryContainer,
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .semantics { contentDescription = "כמות ${task.quantity}" },
                )
            }
        }
    }
}
