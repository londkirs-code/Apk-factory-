package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.local.*

@Composable
internal fun DailyListScreen(
    day: Long, entries: List<DailyEntry>, category: String, padding: PaddingValues,
    onColor: () -> Unit, onDone: (Long, Boolean) -> Unit,
) {
    val tone = listTone("day/$day", LocalListColors.current)
    val accent = colorResource(tone.accent)
    val order = rememberOrdering("day/$day")
    val sorted = order.value.daily(entries)
    val done = entries.count { it.done }
    val scheme = MaterialTheme.colorScheme
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(Modifier.fillMaxSize().padding(padding)) {
            Surface(color = colorResource(tone.background), shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(dailyTitle(day), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        OrderMenu(order)
                        TextButton(onClick = onColor, colors = ButtonDefaults.textButtonColors(contentColor = accent),
                            modifier = Modifier.widthIn(max = 132.dp)) {
                            ToneDot(tone)
                            Spacer(Modifier.width(6.dp))
                            Text(category, Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Icon(Icons.Outlined.ExpandMore, "שינוי קטגוריה", Modifier.size(18.dp))
                        }
                    }
                    if (entries.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (done == entries.size) "הכול בוצע" else "נותרו ${entries.size - done}",
                                style = MaterialTheme.typography.bodyMedium, color = accent)
                            Text("$done מתוך ${entries.size} בוצעו", style = MaterialTheme.typography.bodyMedium)
                        }
                        LinearProgressIndicator(progress = { done.toFloat() / entries.size },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).height(6.dp).clip(CircleShape),
                            color = accent, trackColor = accent.copy(alpha = .14f))
                    }
                }
            }
            if (entries.isEmpty()) {
                Text("אפשר להוסיף משימה בשדה למטה", Modifier.fillMaxWidth().padding(24.dp),
                    textAlign = TextAlign.Center, color = scheme.onSurfaceVariant)
            } else {
                Surface(Modifier.fillMaxWidth().weight(1f, fill = false), shape = RoundedCornerShape(18.dp),
                    color = scheme.surfaceContainerLowest) {
                    LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp)) {
                        items(sorted, key = { it.id }) { entry ->
                            if (entry.id != sorted.first().id) HorizontalDivider(
                                Modifier.padding(start = 52.dp, end = 16.dp), color = scheme.outlineVariant.copy(alpha = .5f))
                            DailyTaskRow(entry.title, entry.done, accent) { onDone(entry.id, it) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DailyTaskRow(title: String, done: Boolean, accent: Color, change: (Boolean) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp)
        .toggleable(value = done, role = Role.Checkbox, onValueChange = change)
        .padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, modifier = Modifier.size(22.dp),
            color = if (done) accent else Color.Transparent,
            border = androidx.compose.foundation.BorderStroke(1.6.dp, if (done) accent else scheme.outline)) {
            if (done) Icon(Icons.Rounded.Check, null, Modifier.padding(3.dp), tint = scheme.surface)
        }
        Spacer(Modifier.width(14.dp))
        Text(title, Modifier.weight(1f), textAlign = TextAlign.Right, style = MaterialTheme.typography.bodyLarge,
            color = if (done) scheme.onSurfaceVariant else scheme.onSurface,
            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None)
    }
}
