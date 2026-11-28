package com.londkirs.barcodia.ui.scan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.londkirs.barcodia.core.ContentParser
import com.londkirs.barcodia.core.ScanHit
import com.londkirs.barcodia.core.ShareHelper
import com.londkirs.barcodia.ui.AppViewModel
import com.londkirs.barcodia.ui.Overlay
import com.londkirs.barcodia.ui.components.AppTopBar
import com.londkirs.barcodia.ui.components.IconBadge
import com.londkirs.barcodia.ui.components.kindIcon

/** Codes collected in continuous scanning mode. */
@Composable
fun BatchScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val list = vm.batch.toList()
    Scaffold(
        topBar = {
            AppTopBar("נאספו ${list.size} ברקודים", onBack = { vm.pop() }, actions = {
                IconButton(onClick = { vm.batch.clear(); vm.pop(); vm.toast("הרשימה נוקתה (ההיסטוריה נשמרה)") }) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "ניקוי הרשימה")
                }
            })
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val all = list.joinToString("\n") { it.text }
                    FilledTonalButton(onClick = { ShareHelper.copyText(context, all) }, modifier = Modifier.weight(1f).height(52.dp)) {
                        Icon(Icons.Filled.ContentCopy, null, Modifier.size(18.dp)); Spacer(Modifier.size(6.dp)); Text("העתקה")
                    }
                    FilledTonalButton(onClick = { ShareHelper.shareText(context, all) }, modifier = Modifier.weight(1f).height(52.dp)) {
                        Icon(Icons.Filled.Share, null, Modifier.size(18.dp)); Spacer(Modifier.size(6.dp)); Text("שיתוף")
                    }
                    FilledTonalButton(onClick = { ShareHelper.exportCsv(context, list) }, modifier = Modifier.weight(1f).height(52.dp)) {
                        Icon(Icons.Filled.FileDownload, null, Modifier.size(18.dp)); Spacer(Modifier.size(6.dp)); Text("CSV")
                    }
                }
            }
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(list, key = { _, h -> h.id }) { i, item ->
                val parsed = ContentParser.parse(item.text, item.type)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth().clickable { vm.push(Overlay.Result(item)) },
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${list.size - i}", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 10.dp))
                        IconBadge(kindIcon(parsed.kind), size = 40)
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${item.type.hebName} · ${parsed.kind.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { vm.batch.remove(item) }) { Icon(Icons.Filled.Close, contentDescription = "הסרה מהרשימה") }
                    }
                }
            }
        }
    }
}

/** Shown when an image contains several barcodes. */
@Composable
fun ImageResultsScreen(vm: AppViewModel, hits: List<ScanHit>) {
    Scaffold(topBar = { AppTopBar("נמצאו ${hits.size} ברקודים בתמונה", onBack = { vm.pop() }) }) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(hits) { _, hit ->
                val parsed = ContentParser.parse(hit.text, hit.type)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "פתיחת התוצאה") {
                        vm.push(Overlay.Result(vm.recordScan(hit), fresh = true))
                    },
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(kindIcon(parsed.kind), size = 40)
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(parsed.headline.ifBlank { hit.text }, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("${hit.type.hebName} · ${parsed.kind.label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
