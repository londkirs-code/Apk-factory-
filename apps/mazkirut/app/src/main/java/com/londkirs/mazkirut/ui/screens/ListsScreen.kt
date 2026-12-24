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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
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
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import com.londkirs.mazkirut.data.local.*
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
    catalog: List<SavedChecklist>,
    names: Map<String,String>,
    archiveCount: Int,
    onDay: (Long) -> Unit,
    onColor: (String) -> Unit,
    onNewTask: () -> Unit,
    series: List<com.londkirs.mazkirut.data.model.Series>,
    callbacks: TaskRowCallbacks,
    contentPadding: PaddingValues,
) {
    val listMap = lists.associateBy { it.id }
    val q = query.trim()
    val order = rememberOrdering("overview")
    val colors = LocalListColors.current
    val prefs = LocalContext.current.getSharedPreferences("list_overview", 0)
    var group by remember { mutableStateOf(prefs.getBoolean("groupByColor", false)) }
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    fun open(key: String) {
        when {
            key == "inbox" -> onOpen(INBOX_LIST)
            key.startsWith("day/") -> onDay(key.substringAfter('/').toLong())
            else -> onOpen(key.substringAfter('/').toLong())
        }
    }
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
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

        item("actions") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onNewList) { Text("＋ רשימה") }
                TextButton(onClick = onNewTask) { Text("＋ משימה") }
                Spacer(Modifier.weight(1f))
                OrderMenu(order)
                Box {
                    TextButton(onClick = { menu = true }) { Text(filter?.let { names[it] ?: ListTone.valueOf(it).label } ?: "צבעים") }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(text = { Text(if (group) "✓ קיבוץ לפי צבע" else "קיבוץ לפי צבע") }, onClick = {
                            group = !group; prefs.edit().putBoolean("groupByColor", group).apply(); menu = false
                        })
                        DropdownMenuItem(text = { Text("כל הצבעים") }, onClick = { filter = null; menu = false })
                        for (tone in ListTone.entries) DropdownMenuItem(leadingIcon = { ToneDot(tone) },
                            text = { Text(names[tone.name] ?: tone.label) }, onClick = { filter = tone.name; menu = false })
                    }
                }
            }
        }
        item("archive") {
            OutlinedButton(onClick = onArchive, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                Icon(Icons.Outlined.Archive, null); Spacer(Modifier.width(8.dp)); Text("ארכיון הרשימות · $archiveCount")
            }
        }
        val visible = order.value.lists(catalog).filter { list ->
            (filter == null || listTone(list.key, colors).name == filter) &&
                (q.isEmpty() || (list.key.startsWith("day/") && "רשימת משימות יומיות".contains(q, true)) || list.title.contains(q, true) || list.items.any { it.title.contains(q, true) })
        }
        val sections = if (group) visible.groupBy { listTone(it.key, colors).ordinal }.toSortedMap() else mapOf(-1 to visible)
        for ((index, section) in sections) {
            if (index >= 0) item("section/$index") {
                val tone = ListTone.entries[index]
                SectionHeader(names[tone.name] ?: tone.label)
            }
            items(section, key = { it.key }) { list ->
                val day = list.key.startsWith("day/")
                val tone = listTone(list.key, colors)
                ListCard(icon = if (day) Icons.Outlined.Today else listIcon(if (list.shopping) ListKind.SHOPPING else if (list.key == "inbox") null else ListKind.LIST),
                    name = if (day) "רשימת משימות יומיות · ${list.title}" else list.title, open = list.items.count { !it.done },
                    done = list.items.count { it.done }, kind = if (list.shopping) ListKind.SHOPPING else ListKind.LIST,
                    tone = tone, category = names[tone.name] ?: tone.label, onColor = { onColor(list.key) }, onClick = { open(list.key) })
            }
        }
        if (visible.isEmpty()) item { Text("אין רשימות מתאימות", Modifier.padding(12.dp)) }
        if (q.isNotEmpty()) {
            val found = tasks.filter {
                (filter == null || listTone(it.listId?.let { id -> "list/$id" } ?: "inbox", colors).name == filter) &&
                    (it.title.contains(q, true) || it.note.contains(q, true))
            }.sortedWith(compareBy<Task> { it.done }.then(taskOrder))
            if (found.isNotEmpty()) {
                item { SectionHeader("משימות שנמצאו") }
                taskItems(found, listMap, now, callbacks)
            }
        }
        if (q.isEmpty() && filter == null) item("series") {
            RepeatCard(series.count { !it.stopped }) { onOpen(SERIES_LIST) }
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
    tone: ListTone,
    category: String,
    onColor: () -> Unit,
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
        colors = CardDefaults.cardColors(containerColor = colorResource(tone.background)),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = CircleShape, color = colors.surface.copy(alpha = 0.65f), modifier = Modifier.size(44.dp)) {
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
            IconButton(onClick = onColor) {
                Box(Modifier.size(18.dp).semantics { contentDescription = "שינוי קטגוריה · $category" }, contentAlignment = Alignment.Center) { ToneDot(tone) }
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
