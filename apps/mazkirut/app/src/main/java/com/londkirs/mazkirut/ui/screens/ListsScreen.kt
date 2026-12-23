package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import com.londkirs.mazkirut.data.model.ListKind
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList
import com.londkirs.mazkirut.ui.components.EmptyState
import com.londkirs.mazkirut.ui.components.SectionHeader
import java.time.LocalDateTime

/** Id used for the built-in "המשימות שלי" list (tasks that belong to no list). */
const val INBOX_LIST = -1L

fun listIcon(kind: ListKind?): ImageVector = when (kind) {
    null -> Icons.Outlined.Inbox
    ListKind.SHOPPING -> Icons.Outlined.ShoppingCart
    ListKind.LIST -> Icons.AutoMirrored.Outlined.ListAlt
}

/** The "משימות" tab: everything in one place, as cards. Tap a card to open it. */
@Composable
fun ListsScreen(
    tasks: List<Task>,
    lists: List<TaskList>,
    now: LocalDateTime,
    query: String,
    onQuery: (String) -> Unit,
    onOpen: (Long) -> Unit,
    onNewList: () -> Unit,
    onArchive: () -> Unit,
    series: List<com.londkirs.mazkirut.data.model.Series>,
    callbacks: TaskRowCallbacks,
    contentPadding: PaddingValues,
) {
    val listMap = lists.associateBy { it.id }
    val q = query.trim()
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item(key = "archive") {
            OutlinedButton(onClick = onArchive, modifier = Modifier.fillMaxWidth()) { Text("ארכיון הרשימות") }
        }
        item(key = "search") {
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                singleLine = true,
                label = { Text("חיפוש בכל המשימות") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQuery("") }) { Icon(Icons.Outlined.Clear, contentDescription = "ניקוי החיפוש") }
                    }
                },
            )
        }

        if (q.isNotEmpty()) {
            val found = tasks.filter { it.title.contains(q, true) || it.note.contains(q, true) }
                .sortedWith(compareBy<Task> { it.done }.then(taskOrder))
            if (found.isEmpty()) {
                item(key = "none") { EmptyState(Icons.Outlined.Search, "לא נמצאו משימות", "נסו מילה אחרת.") }
            } else {
                item(key = "h-found") { SectionHeader("נמצאו ${found.size}") }
                taskItems(found, listMap, now, callbacks)
            }
            return@LazyColumn
        }

        val inbox = tasks.filter { it.listId == null || it.listId !in listMap }
        item(key = "inbox") {
            ListCard(
                icon = listIcon(null),
                name = "המשימות שלי",
                open = inbox.count { !it.done },
                done = inbox.count { it.done },
                kind = null,
                onClick = { onOpen(INBOX_LIST) },
            )
        }
        item(key = "series") {
            val active = series.count { !it.stopped }
            RepeatCard(
                count = active,
                onClick = { onOpen(SERIES_LIST) },
            )
        }
        if (lists.isNotEmpty()) item(key = "h-lists") { SectionHeader("רשימות") }
        items(lists, key = { "list-${it.id}" }) { list ->
            val items = tasks.filter { it.listId == list.id }
            ListCard(
                icon = listIcon(list.listKind),
                name = list.name,
                open = items.count { !it.done },
                done = items.count { it.done },
                kind = list.listKind,
                onClick = { onOpen(list.id) },
            )
        }
        item(key = "new") {
            OutlinedButton(
                onClick = onNewList,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 56.dp),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("רשימה חדשה", style = MaterialTheme.typography.titleSmall)
            }
            if (lists.isEmpty()) {
                Text(
                    "רשימה היא צ'קליסט: כותבים פריט, לוחצים אנטר, וממשיכים ישר לבא. יש גם רשימת קניות שמסדרת את הפריטים לפי מחלקות בסופר.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp, start = 4.dp, end = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun ListCard(
    icon: ImageVector,
    name: String,
    open: Int,
    done: Int,
    kind: ListKind?,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val total = open + done
    val summary = when {
        total == 0 -> "ריקה"
        kind == ListKind.SHOPPING -> if (open == 0) "הכול בעגלה" else "$open לקנות" + if (done > 0) " · $done בעגלה" else ""
        open == 0 -> "הכול בוצע"
        done == 0 -> "$open פתוחות"
        else -> "$done מתוך $total בוצעו"
    }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = CircleShape, color = colors.primaryContainer, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = colors.onPrimaryContainer)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(summary, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                if (total > 0 && kind == ListKind.LIST) {
                    Spacer(Modifier.height(2.dp))
                    LinearProgressIndicator(
                        progress = { done.toFloat() / total },
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.primary,
                        trackColor = colors.surfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun RepeatCard(count: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = CircleShape, color = colors.primaryContainer, modifier = Modifier.size(44.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Repeat, contentDescription = null, tint = colors.onPrimaryContainer)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("תזכורות חוזרות", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (count == 0) "כל יום, כל שבוע, כל חודש, וגם לפי תאריך עברי" else "$count פעילות",
                    style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
                )
            }
        }
    }
}
