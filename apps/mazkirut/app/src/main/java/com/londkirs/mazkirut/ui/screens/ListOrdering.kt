package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.londkirs.mazkirut.data.local.DailyEntry
import com.londkirs.mazkirut.data.local.SavedChecklist
import com.londkirs.mazkirut.data.model.Task

internal enum class ListOrdering(val label: String) {
    DEFAULT("סדר רגיל"),
    NEW("תאריך הוספה · חדש קודם"),
    OLD("תאריך הוספה · ישן קודם"),
    RECENT("שינוי אחרון · חדש קודם"),
    EARLIER("שינוי אחרון · ישן קודם"),
    NAME("שם · א–ת"),
    REVERSE("שם · ת–א");

    fun <T> sort(values: List<T>, created: (T) -> Long, updated: (T) -> Long, title: (T) -> String): List<T> =
        when (this) {
            DEFAULT -> values
            NEW -> values.sortedByDescending(created)
            OLD -> values.sortedBy(created)
            RECENT -> values.sortedByDescending(updated)
            EARLIER -> values.sortedBy(updated)
            NAME -> values.sortedBy { title(it).trim().lowercase() }
            REVERSE -> values.sortedByDescending { title(it).trim().lowercase() }
        }

    fun tasks(values: List<Task>) = sort(values, Task::createdAt, { maxOf(it.updatedAt, it.createdAt) }, Task::title)
    fun daily(values: List<DailyEntry>) = sort(values, DailyEntry::createdAt, DailyEntry::updatedAt, DailyEntry::title)
    fun lists(values: List<SavedChecklist>) = sort(values, SavedChecklist::createdAt, SavedChecklist::updatedAt, SavedChecklist::title)
}

@Composable
internal fun rememberOrdering(key: String): MutableState<ListOrdering> {
    val prefs = LocalContext.current.getSharedPreferences("list_ordering", 0)
    val order = remember(key) {
        mutableStateOf(ListOrdering.entries.firstOrNull { it.name == prefs.getString(key, null) } ?: ListOrdering.DEFAULT)
    }
    LaunchedEffect(key, order.value) { prefs.edit().putString(key, order.value.name).apply() }
    return order
}

@Composable
internal fun OrderMenu(order: MutableState<ListOrdering>) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Outlined.SwapVert, "מיון · ${order.value.label}")
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (choice in ListOrdering.entries) {
                DropdownMenuItem(text = { Text((if (choice == order.value) "✓  " else "") + choice.label) },
                    onClick = { order.value = choice; open = false })
            }
        }
    }
}
