package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.londkirs.mazkirut.data.local.*
import com.londkirs.mazkirut.widget.ListWidget
import kotlinx.coroutines.launch

@Composable
internal fun ListArchiveScreen(archived: List<SavedChecklist>, places: Map<String,String>, folders: List<String>,
    onColor: (String) -> Unit, dao: ArchiveDao, now: Long, onClose: () -> Unit, onMark: (SavedChecklist, ChecklistItem) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var folder by rememberSaveable { mutableStateOf<String?>(null) }
    var create by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }
    var move by rememberSaveable { mutableStateOf<String?>(null) }
    var plan by remember { mutableStateOf<Map<String,String>?>(null) }
    var sortColors by rememberSaveable { mutableStateOf(false) }
    val colors = LocalListColors.current
    val order = rememberOrdering("archive")
    fun back() { if (folder != null) { folder = null; expanded = null } else onClose() }
    Dialog(onDismissRequest = ::back, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    Row {
                        TextButton(onClick = ::back) { Text("חזרה") }
                        Text(folder ?: "ארכיון הרשימות", Modifier.padding(8.dp), style = MaterialTheme.typography.titleLarge)
                    }
                    Row {
                        OrderMenu(order)
                        TextButton(onClick = { sortColors = !sortColors }) { Text(if (sortColors) "✓ מיון לפי צבע" else "מיון לפי צבע") }
                    }
                    if (folder == null) Row {
                        TextButton(onClick = { name = ""; create = true }) { Text("תיקייה חדשה") }
                        TextButton(onClick = { plan = suggestFolders(archived, places, folders) }) { Text("ארגון אוטומטי") }
                    }
                }
                if (folder == null) items(folders, key = { "folder/$it" }) { f ->
                    OutlinedButton(onClick = { folder = f; expanded = null }, modifier = Modifier.fillMaxWidth()) {
                        Text("📁  $f  ·  ${archived.count { places[it.key] == f }}")
                    }
                }
                val visible = order.value.lists(archived).filter { places[it.key].orEmpty() == folder.orEmpty() }
                if (visible.isEmpty()) item { Text(if (folder != null) "התיקייה ריקה" else "אין רשימות מחוץ לתיקיות") }
                items(if (sortColors) visible.sortedBy { listTone(it.key, colors).ordinal } else visible, key = { it.key }) { list ->
                    val tone = listTone(list.key, LocalListColors.current)
                    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.res.colorResource(tone.background))) {
                        Column(Modifier.padding(10.dp)) {
                            TextButton(onClick = { expanded = if (expanded == list.key) null else list.key }) {
                                Text("${if (expanded == list.key) "▾" else "▸"}  ${list.title}  (${list.items.size})")
                            }
                            if (expanded == list.key) {
                                for (entry in list.items) DailyTaskRow(entry.title, entry.done, androidx.compose.ui.res.colorResource(tone.accent)) {
                                    onMark(list, entry)
                                }
                                Row {
                                    TextButton(onClick = { ListWidget.pin(context, list.key) }) { Text("הוספה כווידג׳ט") }
                                    TextButton(onClick = { onColor(list.key) }) { Text("שינוי קטגוריה") }
                                }
                            }
                            Row {
                                TextButton(onClick = { move = list.key }) { Text("העברה לתיקייה") }
                                if (!list.expired(now)) TextButton(onClick = { scope.launch { dao.restore(list.key) } }) { Text("הוצאה מהארכיון") }
                            }
                        }
                    }
                }
            }
        }
    }
    if (create) AlertDialog(onDismissRequest = { create = false }, title = { Text("תיקייה חדשה") },
        text = { OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("שם התיקייה") }) },
        confirmButton = { TextButton(enabled = name.trim().isNotEmpty() && name.trim() !in folders, onClick = {
            val f = name.trim(); scope.launch { dao.add(ArchiveFolder(f)); move?.let { dao.put(ArchivePlace(it, f)); move = null } }; create = false
        }) { Text("יצירה") } })
    if (move != null && !create) AlertDialog(onDismissRequest = { move = null }, title = { Text("העברת הרשימה") },
        text = { LazyColumn {
            item { TextButton(onClick = { name = ""; create = true }) { Text("＋ תיקייה חדשה") } }
            items(listOf("") + folders) { f ->
                TextButton(onClick = { val key = move!!; scope.launch { dao.put(ArchivePlace(key, f)) }; move = null }) {
                    Text(f.ifEmpty { "מחוץ לתיקיות" })
                }
            }
        } }, confirmButton = { TextButton(onClick = { move = null }) { Text("ביטול") } })
    plan?.let { proposed ->
        AlertDialog(onDismissRequest = { plan = null }, title = { Text("ארגון אוטומטי בתיקיות") },
            text = { LazyColumn {
                if (proposed.isEmpty()) item { Text("לא נמצאו רשימות נוספות שאפשר לשייך לתיקייה לפי התוכן שלהן.") }
                for ((f, keys) in proposed.entries.groupBy { it.value }) {
                    item { Text("📁  $f", style = MaterialTheme.typography.titleMedium) }
                    items(keys) { pair -> Text(archived.firstOrNull { it.key == pair.key }?.title.orEmpty()) }
                }
            } }, confirmButton = {
                TextButton(onClick = { scope.launch { dao.organize(proposed) }; plan = null }) {
                    Text(if (proposed.isEmpty()) "סגירה" else "יצירת תיקיות והעברה")
                }
            }, dismissButton = { if (proposed.isNotEmpty()) TextButton(onClick = { plan = null }) { Text("ביטול") } })
    }
}
