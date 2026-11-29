package com.londkirs.mazkirut.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.DrawerItem
import com.londkirs.mazkirut.data.model.DrawerSection
import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.Project
import com.londkirs.mazkirut.data.model.Series
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.util.Format

/** Where a search hit leads. */
sealed interface SearchHit {
    data class OfTask(val task: Task) : SearchHit
    data class OfSeries(val series: Series) : SearchHit
    data class OfDrawer(val item: DrawerItem) : SearchHit
    data class OfHabit(val habit: Habit) : SearchHit
    data class OfProject(val project: Project) : SearchHit
}

/** "חיפוש בכל האפליקציה": tasks, repeating reminders, the drawer, habits and projects. */
@Composable
fun SearchScreen(
    tasks: List<Task>, series: List<Series>, drawer: List<DrawerItem>, habits: List<Habit>, projects: List<Project>,
    onOpen: (SearchHit) -> Unit, onClose: () -> Unit, contentPadding: PaddingValues,
) {
    var q by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    BackHandler(onBack = onClose)
    val query = q.trim()
    fun has(vararg s: String) = query.isNotEmpty() && s.any { it.contains(query, ignoreCase = true) }
    val hits: List<Pair<String, Pair<String, SearchHit>>> = if (query.isEmpty()) emptyList() else buildList {
        tasks.filter { has(it.title, it.note) }.sortedBy { it.done }.forEach {
            val state = when { it.dismissed -> "הוסרה"; it.done -> "בוצעה"; else -> Format.dueLabel(it).ifEmpty { "בלי מועד" } }
            add(it.title to ("משימה · $state" to SearchHit.OfTask(it)))
        }
        series.filter { has(it.title, it.note) }.forEach { add(it.title to ("תזכורת חוזרת" to SearchHit.OfSeries(it))) }
        drawer.filter { has(it.text, it.person) }.forEach {
            val s = DrawerSection.from(it.section)
            add(listOf(it.person, it.text).filter { t -> t.isNotBlank() }.joinToString(" · ") to ("מגירה · ${s.label}" to SearchHit.OfDrawer(it)))
        }
        habits.filter { has(it.title) }.forEach { add(it.title to ("הרגל" to SearchHit.OfHabit(it))) }
        projects.filter { has(it.title, it.goal) }.forEach { add(it.title to ("פרויקט" to SearchHit.OfProject(it))) }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item(key = "field") {
            OutlinedTextField(
                value = q, onValueChange = { q = it }, singleLine = true,
                label = { Text("חיפוש בכל האפליקציה") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).focusRequester(focus),
            )
            if (query.isEmpty()) {
                Text("משימות, תזכורות חוזרות, המגירה, הרגלים ופרויקטים: מקלידים מילה וקופצים אליה.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (hits.isEmpty()) {
                Text("לא נמצא כלום. נסה מילה אחרת.", style = MaterialTheme.typography.bodyLarge)
            }
        }
        items(hits) { (title, rest) ->
            val (kind, hit) = rest
            ListItem(
                headlineContent = { Text(title) },
                supportingContent = { Text(kind) },
                modifier = Modifier.heightIn(min = 56.dp).clickable { onOpen(hit) },
            )
        }
    }
}
