package com.londkirs.mazkirut.ui.screens

import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList
import com.londkirs.mazkirut.ui.components.EmptyState
import com.londkirs.mazkirut.ui.components.SectionHeader
import com.londkirs.mazkirut.ui.components.TaskCard
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.TaskTime
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Sort: by date, then time (untimed last), then higher priority first. */
val taskOrder: Comparator<Task> = compareBy<Task>({ it.dueDate ?: Long.MAX_VALUE }, { it.dueTime ?: Int.MAX_VALUE })
    .thenByDescending { it.priority }
    .thenBy { it.createdAt }

class TaskRowCallbacks(
    val onToggleDone: (Task, Boolean) -> Unit,
    val onOpen: (Task) -> Unit,
    val onActions: (Task) -> Unit,
)

fun LazyListScope.taskItems(
    tasks: List<Task>,
    lists: Map<Long, TaskList>,
    now: LocalDateTime,
    callbacks: TaskRowCallbacks,
    showListName: Boolean = true,
) {
    items(tasks, key = { it.id }) { task ->
        TaskCard(
            task = task,
            listName = if (showListName) task.listId?.let { lists[it]?.name } else null,
            now = now,
            onToggleDone = { callbacks.onToggleDone(task, it) },
            onOpen = { callbacks.onOpen(task) },
            onActions = { callbacks.onActions(task) },
            modifier = Modifier.padding(vertical = 4.dp),
        )
    }
}

@Composable
fun TodayScreen(
    tasks: List<Task>,
    lists: Map<Long, TaskList>,
    now: LocalDateTime,
    callbacks: TaskRowCallbacks,
    contentPadding: PaddingValues,
    dayEndsHour: Int = 0,
) {
    // After midnight, until the chosen hour, it is still "today".
    val today = com.londkirs.mazkirut.util.DayClock.logicalToday(now, dayEndsHour)
    val todayDay = today.toEpochDay()
    val overdue = tasks.filter { TaskTime.isOverdue(it, now) }.sortedWith(taskOrder)
    val dueToday = tasks.filter { !it.done && it.dueDate == todayDay && !TaskTime.isOverdue(it, now) }.sortedWith(taskOrder)
    val doneToday = tasks.filter { t ->
        t.done && t.doneAt != null &&
            Instant.ofEpochMilli(t.doneAt).atZone(ZoneId.systemDefault()).toLocalDate() == today
    }.sortedByDescending { it.doneAt }
    var showDone by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
    ) {
        item(key = "date") {
            Text(
                Format.longDate(today),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
        if (overdue.isEmpty() && dueToday.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = Icons.Outlined.WbSunny,
                    title = if (doneToday.isEmpty()) "אין משימות להיום" else "סיימת את כל מה שהיה להיום",
                    body = "כתבו למטה מה צריך לעשות ולחצו אנטר. אפשר גם \"מחר 17:00\".",
                )
            }
        }
        if (overdue.isNotEmpty()) {
            item(key = "h-overdue") { SectionHeader("באיחור · ${overdue.size}") }
            taskItems(overdue, lists, now, callbacks)
        }
        if (dueToday.isNotEmpty()) {
            item(key = "h-today") { SectionHeader("היום · ${dueToday.size}") }
            taskItems(dueToday, lists, now, callbacks)
        }
        if (doneToday.isNotEmpty()) {
            item(key = "h-done") {
                SectionHeader("בוצעו היום · ${doneToday.size}") {
                    IconButton(onClick = { showDone = !showDone }) {
                        Icon(
                            if (showDone) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (showDone) "הסתרת המשימות שבוצעו" else "הצגת המשימות שבוצעו",
                        )
                    }
                }
            }
            if (showDone) taskItems(doneToday, lists, now, callbacks)
        }
    }
}
