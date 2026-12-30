package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.AssistChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.ListKind
import com.londkirs.mazkirut.data.model.ShoppingHistory
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.ui.components.ChecklistRow
import com.londkirs.mazkirut.ui.components.EmptyState
import com.londkirs.mazkirut.ui.components.SectionHeader
import com.londkirs.mazkirut.util.ShoppingCategories
import com.londkirs.mazkirut.util.ShoppingCategory
import java.time.LocalDateTime

/**
 * One list, as a checklist. Items are added from the quick-add bar below (Enter = next item).
 * Shopping lists: sections by supermarket department, a "בעגלה" (in the cart) part, and one-tap
 * suggestions of what is usually bought.
 */
@Composable
fun ListDetailScreen(
    listKey: String,
    kind: ListKind,
    items: List<Task>,
    history: List<ShoppingHistory>,
    now: LocalDateTime,
    callbacks: TaskRowCallbacks,
    onAddSuggestion: (String) -> Unit,
    onClearDone: () -> Unit,
    onFinishShopping: () -> Unit,
    contentPadding: PaddingValues,
    grid: Boolean = false,
) {
    val shopping = kind == ListKind.SHOPPING
    val order = rememberOrdering(listKey)
    val open = order.value.tasks(items.filter { !it.done })
    val done = order.value.tasks(items.filter { it.done }.sortedByDescending { it.doneAt ?: 0L })
    var showDone by rememberSaveable { mutableStateOf(true) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item(key = "ordering") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(order.value.label, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                OrderMenu(order)
            }
        }
        if (shopping) {
            val inList = items.map { it.title.trim() }.toSet()
            val suggestions = history.map { it.name }.filter { it !in inList }.take(12)
            if (suggestions.isNotEmpty()) {
                item(key = "suggest") {
                    Column(Modifier.padding(top = 8.dp)) {
                        Text(
                            "קונים בדרך כלל",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            suggestions.forEach { name ->
                                AssistChip(
                                    onClick = { onAddSuggestion(name) },
                                    label = { Text(name) },
                                    leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = "הוספת") },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        if (items.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = listIcon(if (shopping) ListKind.SHOPPING else ListKind.LIST),
                    title = if (shopping) "מה צריך לקנות?" else "הרשימה ריקה",
                    body = if (shopping) "כתבו פריט למטה ולחצו אנטר, ואז את הבא. אפשר גם כמות: \"2 חלב\". הפריטים יסתדרו לפי מחלקות בסופר."
                    else "כתבו למטה ולחצו אנטר. אפשר להמשיך מיד לפריט הבא.",
                )
            }
        }

        if (order.value != ListOrdering.DEFAULT && (shopping || !grid)) {
            rows(open, now, callbacks)
        } else if (shopping) {
            // Group by supermarket section, in walking order.
            open.groupBy { ShoppingCategories.categorize(it.title) }
                .toSortedMap(compareBy<ShoppingCategory> { ShoppingCategories.order(it) })
                .forEach { (category, group) ->
                    item(key = "h-${category.id}") { SectionHeader("${category.title} · ${group.size}") }
                    rows(group.sortedBy { it.createdAt }, now, callbacks)
                }
        } else if (grid) {
            // Two small tiles per row.
            items((if (order.value == ListOrdering.DEFAULT) open.sortedWith(taskOrder) else open).chunked(2), key = { row -> "g-" + row.joinToString("-") { it.id.toString() } }) { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { t -> GridTile(t, now, callbacks, Modifier.weight(1f)) }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            rows(open.sortedWith(taskOrder), now, callbacks)
        }

        if (done.isNotEmpty()) {
            item(key = "h-done") {
                HorizontalDivider(Modifier.padding(top = 8.dp))
                SectionHeader(if (shopping) "🛒 בעגלה · ${done.size}" else "בוצעו · ${done.size}") {
                    if (shopping) {
                        TextButton(onClick = onFinishShopping, modifier = Modifier.heightIn(min = 48.dp)) { Text("סיימתי לקנות") }
                    } else {
                        TextButton(onClick = onClearDone, modifier = Modifier.heightIn(min = 48.dp)) { Text("ניקוי") }
                        IconButton(onClick = { showDone = !showDone }) {
                            Icon(
                                if (showDone) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (showDone) "הסתרת מה שבוצע" else "הצגת מה שבוצע",
                            )
                        }
                    }
                }
            }
            if (shopping || showDone) rows(done, now, callbacks)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.rows(
    tasks: List<Task>,
    now: LocalDateTime,
    callbacks: TaskRowCallbacks,
) {
    items(tasks, key = { it.id }) { task ->
        ChecklistRow(
            task = task,
            now = now,
            onToggleDone = { callbacks.onToggleDone(task, it) },
            onOpen = { callbacks.onOpen(task) },
            onActions = { callbacks.onActions(task) },
            onSaveTarget = callbacks.onSaveTarget,
            modifier = Modifier.animateItem(),
        )
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun GridTile(task: Task, now: LocalDateTime, callbacks: TaskRowCallbacks, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    androidx.compose.material3.Card(
        modifier = modifier
            .heightIn(min = 96.dp)
            .combinedClickable(
                onClick = { callbacks.onOpen(task) }, onClickLabel = "פרטים",
                onLongClick = { callbacks.onActions(task) }, onLongClickLabel = "פעולות",
            ),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(10.dp)) {
            val emoji = task.emoji.ifEmpty { com.londkirs.mazkirut.util.TaskEmoji.guess(task.title) }
            Text(listOf(emoji, task.title).filter { it.isNotEmpty() }.joinToString(" "), style = MaterialTheme.typography.bodyLarge, maxLines = 3)
            val due = com.londkirs.mazkirut.util.Format.dueLabel(task, now.toLocalDate())
            if (due.isNotEmpty()) Text(due, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
            androidx.compose.material3.TextButton(onClick = { callbacks.onToggleDone(task, true) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("בוצע") }
        }
    }
}
