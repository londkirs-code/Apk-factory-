package com.londkirs.mazkirut.ui.screens

import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList
import com.londkirs.mazkirut.ui.components.EmptyState
import com.londkirs.mazkirut.ui.components.SectionHeader
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime

/** Which tasks the "משימות" tab shows. */
sealed interface ListFilter {
    data object All : ListFilter
    data object NoList : ListFilter
    data class OfList(val id: Long) : ListFilter
}

@Composable
fun TasksScreen(
    tasks: List<Task>,
    lists: List<TaskList>,
    now: LocalDateTime,
    query: String,
    onQuery: (String) -> Unit,
    filter: ListFilter,
    onFilter: (ListFilter) -> Unit,
    showDone: Boolean,
    onShowDone: (Boolean) -> Unit,
    onManageLists: () -> Unit,
    callbacks: TaskRowCallbacks,
    contentPadding: PaddingValues,
) {
    val listMap = lists.associateBy { it.id }
    val q = query.trim()
    val visible = tasks.asSequence()
        .filter { showDone || !it.done }
        .filter {
            when (filter) {
                ListFilter.All -> true
                ListFilter.NoList -> it.listId == null || it.listId !in listMap
                is ListFilter.OfList -> it.listId == filter.id
            }
        }
        .filter { q.isEmpty() || it.title.contains(q, ignoreCase = true) || it.note.contains(q, ignoreCase = true) }
        .sortedWith(compareBy<Task> { it.done }.then(taskOrder))
        .toList()

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item(key = "search") {
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                singleLine = true,
                label = { Text("חיפוש במשימות") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQuery("") }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "ניקוי החיפוש")
                        }
                    }
                },
            )
        }
        item(key = "filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = filter == ListFilter.All, onClick = { onFilter(ListFilter.All) },
                    label = { Text("הכול") }, modifier = Modifier.heightIn(min = 48.dp),
                )
                lists.forEach { list ->
                    FilterChip(
                        selected = filter == ListFilter.OfList(list.id), onClick = { onFilter(ListFilter.OfList(list.id)) },
                        label = { Text(list.name) }, modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
                FilterChip(
                    selected = filter == ListFilter.NoList, onClick = { onFilter(ListFilter.NoList) },
                    label = { Text("בלי רשימה") }, modifier = Modifier.heightIn(min = 48.dp),
                )
                AssistChip(
                    onClick = onManageLists,
                    label = { Text("ניהול רשימות") },
                    leadingIcon = { Icon(Icons.Outlined.EditNote, contentDescription = null) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
        item(key = "showDone") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(value = showDone, onValueChange = onShowDone, role = Role.Switch),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("להציג גם משימות שבוצעו", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                Switch(checked = showDone, onCheckedChange = null)
            }
        }

        if (visible.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = if (q.isNotEmpty()) Icons.Outlined.Search else Icons.Outlined.TaskAlt,
                    title = if (q.isNotEmpty()) "לא נמצאו משימות" else "אין כאן משימות פתוחות",
                    body = if (q.isNotEmpty()) "נסו מילה אחרת, או בחרו \"הכול\"." else "אפשר להוסיף משימה בכפתור ➕ למטה.",
                )
            }
        } else if (filter == ListFilter.All && q.isEmpty()) {
            // Group by list: first tasks without a list, then each list in order.
            val groups = visible.groupBy { t -> t.listId?.takeIf { it in listMap } }
            groups[null]?.let { group ->
                item(key = "h-none") { SectionHeader("בלי רשימה · ${group.count { !it.done }}") }
                taskItems(group, listMap, now, callbacks, showListName = false)
            }
            lists.forEach { list ->
                groups[list.id]?.let { group ->
                    item(key = "h-${list.id}") { SectionHeader("${list.name} · ${group.count { !it.done }}") }
                    taskItems(group, listMap, now, callbacks, showListName = false)
                }
            }
        } else {
            taskItems(visible, listMap, now, callbacks, showListName = filter == ListFilter.All)
        }
    }
}
