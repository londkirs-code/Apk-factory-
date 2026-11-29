package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.Series
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.ui.components.EmptyState
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.Recurrence
import com.londkirs.mazkirut.util.toRule

/** Id used for the "תזכורות חוזרות" screen inside the "משימות" tab. */
const val SERIES_LIST = -2L

private const val WEEK_MS = 7 * 86_400_000L

@Composable
fun SeriesScreen(
    series: List<Series>,
    tasks: List<Task>,
    onNew: () -> Unit,
    onEdit: (Series) -> Unit,
    onPause: (Series, Long) -> Unit,
    onResume: (Series) -> Unit,
    onStop: (Series) -> Unit,
    onDelete: (Series) -> Unit,
    contentPadding: PaddingValues,
) {
    val now = System.currentTimeMillis()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item(key = "new") {
            OutlinedButton(onClick = onNew, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).heightIn(min = 56.dp)) {
                Text("תזכורת חוזרת חדשה")
            }
        }
        if (series.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    Icons.Outlined.Repeat, "אין תזכורות חוזרות",
                    "למשל: \"כל ערב ב־21:00 לקחת כדור\". אפשר גם לכתוב את זה בשורת ההוספה: \"כל יום ב־8 לקחת כדור\".",
                )
            }
        }
        items(series, key = { it.id }) { s ->
            val next = tasks.filter { it.seriesId == s.id && !it.done }.minByOrNull { (it.dueDate ?: 0) * 1440 + (it.dueTime ?: 0) }
            val status = when {
                s.stopped -> "נעצרה"
                s.pausedUntil != null && s.pausedUntil > now ->
                    if (s.pausedUntil == Long.MAX_VALUE) "מושהית עד שתחדש" else "מושהית"
                next != null -> "הבאה: ${Format.dueLabel(next)}"
                else -> ""
            }
            SeriesCard(s, status, onEdit, onPause, onResume, onStop, onDelete, now)
        }
    }
}

@Composable
private fun SeriesCard(
    s: Series, status: String,
    onEdit: (Series) -> Unit, onPause: (Series, Long) -> Unit, onResume: (Series) -> Unit,
    onStop: (Series) -> Unit, onDelete: (Series) -> Unit, now: Long,
) {
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val inactive = s.stopped || (s.pausedUntil ?: 0) > now
    Card(
        onClick = { onEdit(s) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(start = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(s.title, style = MaterialTheme.typography.titleMedium,
                    color = if (inactive) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                Text(Recurrence.describe(s.toRule()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (status.isNotEmpty()) Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Outlined.MoreVert, contentDescription = "פעולות: ${s.title}") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("עריכה") }, onClick = { menu = false; onEdit(s) })
                    if (inactive) {
                        DropdownMenuItem(text = { Text("לחדש עכשיו") }, onClick = { menu = false; onResume(s) })
                    } else {
                        DropdownMenuItem(text = { Text("להשהות לשבוע") }, onClick = { menu = false; onPause(s, now + WEEK_MS) })
                        DropdownMenuItem(text = { Text("להשהות לחודש") }, onClick = { menu = false; onPause(s, now + 30 * 86_400_000L) })
                        DropdownMenuItem(text = { Text("להשהות עד שאחדש") }, onClick = { menu = false; onPause(s, Long.MAX_VALUE) })
                        DropdownMenuItem(text = { Text("לעצור לגמרי") }, onClick = { menu = false; onStop(s) })
                    }
                    DropdownMenuItem(text = { Text("מחיקה") }, onClick = { menu = false; confirmDelete = true })
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("למחוק את \"${s.title}\"?") },
            text = { Text("התזכורת החוזרת תימחק, וגם המופע הבא שלה. מה שכבר בוצע נשאר.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete(s) }) { Text("מחיקה", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("ביטול") } },
        )
    }
}
