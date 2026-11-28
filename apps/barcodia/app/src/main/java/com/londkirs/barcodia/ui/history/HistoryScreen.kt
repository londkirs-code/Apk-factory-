package com.londkirs.barcodia.ui.history

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.londkirs.barcodia.core.ContentParser
import com.londkirs.barcodia.core.ShareHelper
import com.londkirs.barcodia.model.HistoryItem
import com.londkirs.barcodia.model.ItemSource
import com.londkirs.barcodia.ui.AppViewModel
import com.londkirs.barcodia.ui.Overlay
import com.londkirs.barcodia.ui.Tab
import com.londkirs.barcodia.ui.components.AppTopBar
import com.londkirs.barcodia.ui.components.ConfirmDialog
import com.londkirs.barcodia.ui.components.IconBadge
import com.londkirs.barcodia.ui.components.kindIcon
import com.londkirs.barcodia.ui.components.rememberScanPhoto
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import java.util.Calendar

private enum class Filter(val label: String) { ALL("הכול"), SCANNED("נסרקו"), CREATED("נוצרו"), FAVORITES("מועדפים") }

private fun relativeTime(ts: Long): String {
    val diff = System.currentTimeMillis() - ts
    val min = diff / 60_000
    return when {
        min < 1 -> "עכשיו"
        min < 60 -> "לפני $min דק׳"
        min < 60 * 24 -> "לפני ${min / 60} שע׳"
        else -> {
            val c = Calendar.getInstance().apply { timeInMillis = ts }
            "%d/%d/%d".format(c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR) % 100)
        }
    }
}

@Composable
fun HistoryScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val all by vm.history.items.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var filterName by rememberSaveable { mutableStateOf(Filter.ALL.name) }
    val filter = Filter.valueOf(filterName)
    var menu by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }

    val items = remember(all, query, filter) {
        all.filter {
            when (filter) {
                Filter.ALL -> true
                Filter.SCANNED -> it.source == ItemSource.SCANNED
                Filter.CREATED -> it.source == ItemSource.CREATED
                Filter.FAVORITES -> it.favorite
            }
        }.filter {
            query.isBlank() || it.text.contains(query, true) || it.note.contains(query, true) ||
                it.type.hebName.contains(query, true) || it.type.title.contains(query, true)
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "היסטוריה",
                actions = {
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "אפשרויות נוספות") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text("ייצוא לקובץ CSV") },
                                leadingIcon = { Icon(Icons.Filled.FileDownload, null) },
                                enabled = all.isNotEmpty(),
                                onClick = { menu = false; ShareHelper.exportCsv(context, items) },
                            )
                            DropdownMenuItem(
                                text = { Text("ניקוי ההיסטוריה") },
                                leadingIcon = { Icon(Icons.Filled.DeleteSweep, null) },
                                enabled = all.isNotEmpty(),
                                onClick = { menu = false; confirmClear = true },
                            )
                        }
                    }
                },
            )
        },
    ) { pad ->
        Column(Modifier.fillMaxSize().padding(pad)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("חיפוש בתוכן, בהערות או בסוג") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, contentDescription = "ניקוי החיפוש") }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            )
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Filter.entries.forEach { f ->
                    val count = when (f) {
                        Filter.ALL -> all.size
                        Filter.SCANNED -> all.count { it.source == ItemSource.SCANNED }
                        Filter.CREATED -> all.count { it.source == ItemSource.CREATED }
                        Filter.FAVORITES -> all.count { it.favorite }
                    }
                    FilterChip(selected = filter == f, onClick = { filterName = f.name }, label = { Text("${f.label} ($count)") })
                }
            }
            if (items.isEmpty()) {
                EmptyState(
                    if (all.isEmpty()) "עדיין אין כאן כלום" else "לא נמצאו תוצאות",
                    if (all.isEmpty()) "כל ברקוד שתסרקו או תיצרו יישמר כאן במכשיר — בלי ענן ובלי אינטרנט."
                    else "נסו מילת חיפוש אחרת או סינון אחר.",
                    showScan = all.isEmpty(),
                    onScan = { vm.tab = Tab.SCAN },
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items, key = { it.id }) { item ->
                        HistoryRow(vm, item)
                    }
                }
            }
        }
    }
    if (confirmClear) {
        val favs = all.count { it.favorite }
        ConfirmDialog(
            title = "לנקות את ההיסטוריה?",
            text = if (favs > 0) "כל הברקודים יימחקו, חוץ מ־$favs מועדפים." else "כל הברקודים יימחקו מהמכשיר.",
            confirm = "ניקוי",
            onConfirm = { vm.history.clear(keepFavorites = true); vm.toast("ההיסטוריה נוקתה") },
            onDismiss = { confirmClear = false },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryRow(vm: AppViewModel, item: HistoryItem) {
    val context = LocalContext.current
    val parsed = remember(item.text, item.type) { ContentParser.parse(item.text, item.type) }
    var menu by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth()
            .combinedClickable(
                onClickLabel = "פתיחה",
                onLongClickLabel = "אפשרויות",
                onClick = { vm.push(Overlay.Result(item)) },
                onLongClick = { menu = true },
            )
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(if (item.favorite) "הסרה מהמועדפים" else "הוספה למועדפים") { vm.toggleFavorite(item); true },
                    CustomAccessibilityAction("העתקה") { ShareHelper.copyText(context, item.text); true },
                    CustomAccessibilityAction("מחיקה") { vm.delete(item); true },
                )
            },
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            val thumb = if (item.source == ItemSource.SCANNED) rememberScanPhoto(item.id, vm.photoVersion, 160) else null
            if (thumb != null) {
                androidx.compose.foundation.Image(
                    bitmap = thumb.asImageBitmap(),
                    contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
                )
            } else IconBadge(
                kindIcon(parsed.kind),
                bg = if (item.source == ItemSource.SCANNED) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                tint = if (item.source == ItemSource.SCANNED) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.note.ifBlank { parsed.headline.ifBlank { item.text } },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${parsed.kind.label} · ${item.type.hebName} · ${if (item.source == ItemSource.SCANNED) "נסרק" else "נוצר"} · ${relativeTime(item.timestamp)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = { vm.toggleFavorite(item) }) {
                Icon(
                    if (item.favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                    contentDescription = if (item.favorite) "הסרה מהמועדפים" else "הוספה למועדפים",
                    tint = if (item.favorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "אפשרויות") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("העתקה") }, leadingIcon = { Icon(Icons.Filled.ContentCopy, null) },
                        onClick = { menu = false; ShareHelper.copyText(context, item.text) },
                    )
                    DropdownMenuItem(
                        text = { Text("שיתוף טקסט") }, leadingIcon = { Icon(Icons.Filled.Share, null) },
                        onClick = { menu = false; ShareHelper.shareText(context, item.text) },
                    )
                    DropdownMenuItem(
                        text = { Text("מחיקה") }, leadingIcon = { Icon(Icons.Filled.Delete, null) },
                        onClick = { menu = false; vm.delete(item); vm.toast("נמחק") },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState(title: String, text: String, showScan: Boolean, onScan: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        IconBadge(Icons.Filled.History, size = 88)
        Spacer(Modifier.height(18.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        if (showScan) {
            Spacer(Modifier.height(20.dp))
            FilledTonalButton(onClick = onScan) {
                Icon(Icons.Filled.QrCodeScanner, null); Spacer(Modifier.size(8.dp)); Text("לסריקה הראשונה")
            }
        }
    }
}
