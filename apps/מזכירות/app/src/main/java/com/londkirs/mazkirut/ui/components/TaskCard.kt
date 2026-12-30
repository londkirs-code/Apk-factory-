package com.londkirs.mazkirut.ui.components

import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.Priority
import com.londkirs.mazkirut.data.model.Task
import androidx.compose.runtime.remember
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.TaskEmoji
import com.londkirs.mazkirut.util.TaskTime
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime

fun alertIcon(type: AlertType): ImageVector = when (type) {
    AlertType.AUTO -> Icons.Outlined.Notifications
    AlertType.GENTLE -> Icons.Outlined.NotificationsNone
    AlertType.NORMAL -> Icons.Outlined.Notifications
    AlertType.FULL_SCREEN -> Icons.Outlined.Fullscreen
    AlertType.ALARM -> Icons.Outlined.Alarm
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun TaskCard(
    task: Task,
    listName: String?,
    now: LocalDateTime,
    onToggleDone: (Boolean) -> Unit,
    onOpen: () -> Unit,
    onActions: () -> Unit,
    modifier: Modifier = Modifier,
    onSaveTarget: (Task, String) -> Unit = { _, _ -> },
) {
    val overdue = TaskTime.isOverdue(task, now)
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onOpen,
                onClickLabel = "עריכת המשימה",
                onLongClick = onActions,
                onLongClickLabel = "פעולות על המשימה",
            ),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = task.done,
                onCheckedChange = onToggleDone,
                modifier = Modifier.semantics {
                    contentDescription = if (task.done) "בטל סימון בוצע: ${task.title}" else "סמן כבוצע: ${task.title}"
                },
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val emoji = task.emoji.ifEmpty { TaskEmoji.guess(task.title) }
                Text(
                    text = listOf(emoji, task.title, if (task.imagePath != null) "📷" else "").filter { it.isNotEmpty() }.joinToString(" "),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (task.done) colors.onSurfaceVariant else colors.onSurface,
                    textDecoration = if (task.done) TextDecoration.LineThrough else null,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                val due = Format.dueLabel(task, now.toLocalDate())
                // "ביחד": who sent it, who added it to a shared list, who finished it (not when it is me).
                val people = remember(task.fromName, task.addedBy, task.addedByName, task.doneBy, task.doneByName, task.done) { peopleLabel(task) }
                val hasMeta = due.isNotEmpty() || listName != null || task.priority != Priority.REGULAR || task.remindAt != null ||
                    task.seriesId != null || task.snoozeCount >= 2 || task.dismissed || people != null
                if (hasMeta) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (due.isNotEmpty()) {
                            MetaText(
                                text = if (overdue) "באיחור · $due" else due,
                                color = if (overdue) colors.error else colors.onSurfaceVariant,
                            )
                        }
                        if (task.seriesId != null) MetaIcon(Icons.Outlined.Repeat, "תזכורת חוזרת")
                        if (task.snoozeCount >= 2 && !task.done) MetaText("נדחתה ${task.snoozeCount}", colors.onSurfaceVariant)
                        if (task.dismissed) MetaText("לא רלוונטי", colors.onSurfaceVariant)
                        if (task.remindAt != null && !task.done) {
                            val type = AlertType.from(task.alertType)
                            MetaIcon(alertIcon(type), "תזכורת ${Format.alertName(type)}")
                        }
                        if (task.priority != Priority.REGULAR) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val c = when { task.priority == Priority.URGENT -> colors.error; task.priority == Priority.LOW -> colors.onSurfaceVariant; else -> colors.primary }
                                Icon(Icons.Outlined.Flag, contentDescription = null, tint = c, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(2.dp))
                                MetaText(Format.priorityName(task.priority), c)
                            }
                        }
                        if (listName != null) MetaText(listName, colors.onSurfaceVariant)
                        if (people != null) MetaText(people, colors.primary)
                    }
                }
                if (!task.done) TaskActionChip(task, onSaveTarget)
            }
            IconButton(onClick = onActions) {
                Icon(Icons.Outlined.MoreVert, contentDescription = "פעולות נוספות: ${task.title}")
            }
        }
    }
}

@Composable
private fun MetaText(text: String, color: Color) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
}

@Composable
private fun MetaIcon(icon: ImageVector, description: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = description, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
    }
}

/** "מאת נועה", "נוסף ע״י נועה", "✓ נועה". Null when it is all mine. */
private fun peopleLabel(task: Task): String? {
    val me = runCatching { com.londkirs.mazkirut.data.sync.Account.current()?.uid }.getOrNull()
    val short = com.londkirs.mazkirut.util.Members::shortName
    return when {
        task.done && task.doneBy != null && task.doneBy != me && task.doneByName.isNotBlank() -> "✓ " + short(task.doneByName)
        task.fromName.isNotBlank() -> "מאת " + short(task.fromName)
        task.addedBy != null && task.addedBy != me && task.addedByName.isNotBlank() -> "נוסף ע״י " + short(task.addedByName)
        else -> null
    }
}
