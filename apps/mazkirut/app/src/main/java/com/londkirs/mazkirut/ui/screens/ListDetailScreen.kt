package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.horizontalScroll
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
    kind: ListKind,
    items: List<Task>,
    history: List<ShoppingHistory>,
    now: LocalDateTime,
    callbacks: TaskRowCallbacks,
    onAddSuggestion: (String) -> Unit,
    onClearDone: () -> Unit,
    onFinishShopping: () -> Unit,
    contentPadding: PaddingValues,
) {
    val shopping = kind == ListKind.SHOPPING
    val open = items.filter { !it.done }
    val done = items.filter { it.done }.sortedByDescending { it.doneAt ?: 0L }
    var showDone by rememberSaveable { mutableStateOf(true) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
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

        if (shopping) {
            // Group by supermarket section, in walking order.
            open.groupBy { ShoppingCategories.categorize(it.title) }
                .toSortedMap(compareBy<ShoppingCategory> { ShoppingCategories.order(it) })
                .forEach { (category, group) ->
                    item(key = "h-${category.id}") { SectionHeader("${category.title} · ${group.size}") }
                    rows(group.sortedBy { it.createdAt }, now, callbacks)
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
            modifier = Modifier.animateItem(),
        )
    }
}
