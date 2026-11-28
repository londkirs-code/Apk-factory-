package com.londkirs.barcodia.ui.result

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.londkirs.barcodia.core.BarcodeStyle
import com.londkirs.barcodia.core.ContentAction
import com.londkirs.barcodia.core.ContentKind
import com.londkirs.barcodia.core.ContentParser
import com.londkirs.barcodia.core.ShareHelper
import com.londkirs.barcodia.model.HistoryItem
import com.londkirs.barcodia.model.ItemSource
import com.londkirs.barcodia.ui.AppViewModel
import com.londkirs.barcodia.ui.Overlay
import com.londkirs.barcodia.ui.components.AppTopBar
import com.londkirs.barcodia.ui.components.BarcodeCard
import com.londkirs.barcodia.ui.components.ConfirmDialog
import com.londkirs.barcodia.ui.components.IconBadge
import com.londkirs.barcodia.ui.components.KeyValueRow
import com.londkirs.barcodia.ui.components.SectionTitle
import com.londkirs.barcodia.ui.components.ShareSheet
import com.londkirs.barcodia.ui.components.actionIcon
import com.londkirs.barcodia.ui.components.kindIcon
import com.londkirs.barcodia.ui.components.rememberBarcodeBitmap
import com.londkirs.barcodia.ui.components.rememberScanPhoto
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import com.londkirs.barcodia.ui.theme.MonoStyle
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultScreen(vm: AppViewModel, initial: HistoryItem, fresh: Boolean) {
    val context = LocalContext.current
    val items by vm.history.items.collectAsState()
    val item = items.firstOrNull { it.id == initial.id } ?: initial
    val parsed = remember(item.text, item.type) { ContentParser.parse(item.text, item.type) }
    val settings by vm.settingsStore.settings.collectAsState()
    var showShare by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmOpen by remember { mutableStateOf<ContentAction.OpenUrl?>(null) }
    var editNote by remember { mutableStateOf(false) }

    fun run(action: ContentAction) {
        if (action is ContentAction.OpenUrl && settings.confirmLinks) confirmOpen = action
        else ShareHelper.perform(context, action)
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = if (item.source == ItemSource.SCANNED) (if (fresh) "נסרק בהצלחה" else "ברקוד שנסרק") else "ברקוד שיצרתם",
                onBack = { vm.pop() },
                actions = {
                    IconButton(onClick = { vm.toggleFavorite(item) }) {
                        Icon(
                            if (item.favorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = if (item.favorite) "הסרה מהמועדפים" else "הוספה למועדפים",
                            tint = if (item.favorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Filled.Delete, contentDescription = "מחיקה") }
                },
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)
                .navigationBarsPadding(),
        ) {
            // Header: content kind + barcode type
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                IconBadge(kindIcon(parsed.kind), size = 52)
                Spacer(Modifier.size(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(parsed.kind.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(
                        parsed.headline.ifBlank { item.text.take(60) },
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = { vm.push(Overlay.TypeInfo(item.type)) },
                    label = { Text(item.type.hebName) },
                    leadingIcon = { Icon(Icons.Filled.Info, null, Modifier.size(18.dp)) },
                )
                AssistChip(onClick = {}, label = { Text(item.type.category.label) })
                if (item.isBinary) AssistChip(onClick = {}, label = { Text("נתונים בינאריים") })
            }

            // Primary contextual actions
            if (parsed.actions.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                val primary = parsed.actions.first()
                Button(
                    onClick = { run(primary) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                ) {
                    Icon(actionIcon(primary), null)
                    Spacer(Modifier.size(10.dp))
                    Text(primary.label, style = MaterialTheme.typography.titleMedium)
                }
                if (parsed.actions.size > 1) {
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        parsed.actions.drop(1).forEach { a ->
                            FilledTonalButton(onClick = { run(a) }) {
                                Icon(actionIcon(a), null, Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(a.label)
                            }
                        }
                    }
                }
            }

            // Image embedded inside the barcode itself
            val embedded = remember(item.text) {
                ContentParser.embeddedImage(item.text)?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) }
            }
            if (embedded != null) {
                Spacer(Modifier.height(12.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        androidx.compose.foundation.Image(
                            bitmap = embedded.asImageBitmap(),
                            contentDescription = "התמונה שבתוך הברקוד",
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = {
                                val big = android.graphics.Bitmap.createScaledBitmap(embedded, embedded.width * 6, embedded.height * 6, true)
                                val ok = ShareHelper.saveToGallery(context, big, "image")
                                ShareHelper.toast(context, if (ok) "התמונה נשמרה בגלריה" else "השמירה נכשלה")
                            }) { Text("שמירה בגלריה") }
                            FilledTonalButton(onClick = {
                                ShareHelper.shareImage(context, android.graphics.Bitmap.createScaledBitmap(embedded, embedded.width * 6, embedded.height * 6, true), "image")
                            }) { Text("שיתוף") }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { ShareHelper.copyText(context, item.text) }, modifier = Modifier.weight(1f).height(52.dp)) {
                    Icon(Icons.Filled.ContentCopy, null, Modifier.size(18.dp)); Spacer(Modifier.size(6.dp)); Text("העתקה")
                }
                OutlinedButton(onClick = { showShare = true }, modifier = Modifier.weight(1f).height(52.dp)) {
                    Icon(Icons.Filled.Share, null, Modifier.size(18.dp)); Spacer(Modifier.size(6.dp)); Text("שיתוף")
                }
            }

            // Fields
            if (parsed.fields.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.padding(16.dp)) {
                        SectionTitle("פרטים")
                        parsed.fields.forEachIndexed { i, (k, v) ->
                            if (k == "אזהרה") {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                                    Icon(Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.error)
                                    Spacer(Modifier.size(8.dp))
                                    Text(v, color = MaterialTheme.colorScheme.error)
                                }
                            } else SelectionContainer { KeyValueRow(k, v) }
                            if (i < parsed.fields.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }

            // Raw content
            Spacer(Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle("התוכן המלא")
                    SelectionContainer {
                        Text(
                            if (parsed.kind == ContentKind.IMAGE && item.text.length > 160) item.text.take(160) + "…" else item.text,
                            style = if (parsed.kind == ContentKind.TEXT) MaterialTheme.typography.bodyLarge
                            else MonoStyle.merge(MaterialTheme.typography.bodyMedium).copy(textDirection = TextDirection.Content),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "${item.text.length} תווים · ${item.byteCount.takeIf { it > 0 } ?: item.text.toByteArray().size} בתים",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Barcode image (regenerated locally when the type can be created)
            Spacer(Modifier.height(16.dp))
            val previewType = if (item.type.canCreate) item.type else com.londkirs.barcodia.model.BarcodeType.QR_CODE
            val rendered = rememberBarcodeBitmap(previewType, item.text, BarcodeStyle(ecLevel = com.londkirs.barcodia.core.EcLevel.M), 900)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                BarcodeCard(rendered, "ברקוד ${previewType.hebName}", onClick = { vm.push(Overlay.Display(item)) })
            }
            if (!item.type.canCreate) {
                Text(
                    "את ${item.type.hebName} אפשר רק לסרוק, לכן מוצג כאן קוד QR עם אותו תוכן.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                )
            }
            Text(
                "הקישו על הברקוד להצגה במסך מלא ובבהירות מרבית — נוח לסריקה מהטלפון.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )

            // Camera photo taken at scan time
            val photo = rememberScanPhoto(item.id, vm.photoVersion)
            if (photo != null) {
                Spacer(Modifier.height(16.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.padding(16.dp)) {
                        SectionTitle("הצילום מהסריקה")
                        androidx.compose.foundation.Image(
                            bitmap = photo.asImageBitmap(),
                            contentDescription = "צילום הברקוד כפי שנסרק",
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp)),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = {
                                val ok = ShareHelper.saveToGallery(context, photo, "scan")
                                ShareHelper.toast(context, if (ok) "הצילום נשמר בגלריה" else "השמירה נכשלה")
                            }) { Text("שמירה בגלריה") }
                            FilledTonalButton(onClick = { ShareHelper.shareImage(context, photo, "scan", item.text) }) { Text("שיתוף הצילום") }
                        }
                    }
                }
            }

            // Note
            Spacer(Modifier.height(16.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "עריכת הערה") { editNote = true },
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.Notes, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("הערה", style = MaterialTheme.typography.titleSmall)
                        Text(
                            item.note.ifBlank { "הוסיפו הערה כדי למצוא את הברקוד בקלות" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(Icons.Filled.Edit, contentDescription = "עריכת הערה")
                }
            }

            // Meta
            Spacer(Modifier.height(16.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle("מידע טכני")
                    KeyValueRow("סוג ברקוד", "${item.type.hebName} (${item.type.title})")
                    KeyValueRow("מקור", if (item.source == ItemSource.SCANNED) "נסרק" else "נוצר באפליקציה")
                    KeyValueRow(
                        "מועד",
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale("iw")).format(Date(item.timestamp)),
                    )
                    if (item.ecLevel.isNotBlank()) KeyValueRow("תיקון שגיאות", item.ecLevel)
                }
            }

            Spacer(Modifier.height(16.dp))
            TextButton(
                onClick = { vm.editInCreator(item.text, item.type) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Edit, null); Spacer(Modifier.size(8.dp)); Text("עריכה ויצירת ברקוד חדש מהתוכן")
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showShare) {
        val shareType = if (item.type.canCreate) item.type else com.londkirs.barcodia.model.BarcodeType.QR_CODE
        ShareSheet(
            type = shareType,
            content = item.text,
            style = BarcodeStyle(),
            title = item.note.ifBlank { parsed.headline },
            onDismiss = { showShare = false },
            onFullscreen = { showShare = false; vm.push(Overlay.Display(item)) },
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "למחוק את הברקוד?",
            text = "הברקוד יימחק מההיסטוריה. אי אפשר לבטל את הפעולה.",
            confirm = "מחיקה",
            onConfirm = { vm.delete(item); vm.pop(); vm.toast("הברקוד נמחק") },
            onDismiss = { confirmDelete = false },
        )
    }
    confirmOpen?.let { a ->
        AlertDialog(
            onDismissRequest = { confirmOpen = null },
            title = { Text("לפתוח את הקישור?") },
            text = {
                Column {
                    Text("הקישור ייפתח בדפדפן. ודאו שאתם סומכים על המקור:")
                    Spacer(Modifier.height(8.dp))
                    Text(a.url, style = MonoStyle.merge(MaterialTheme.typography.bodyMedium), fontWeight = FontWeight.SemiBold)
                }
            },
            confirmButton = { TextButton(onClick = { confirmOpen = null; ShareHelper.perform(context, a) }) { Text("פתיחה") } },
            dismissButton = {
                TextButton(onClick = { confirmOpen = null; ShareHelper.copyText(context, a.url) }) { Text("העתקה בלבד") }
            },
        )
    }
    if (editNote) {
        var text by remember { mutableStateOf(item.note) }
        AlertDialog(
            onDismissRequest = { editNote = false },
            title = { Text("הערה לברקוד") },
            text = {
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    label = { Text("הערה") }, modifier = Modifier.fillMaxWidth(), minLines = 2,
                )
            },
            confirmButton = { TextButton(onClick = { vm.setNote(item, text.trim()); editNote = false }) { Text("שמירה") } },
            dismissButton = { TextButton(onClick = { editNote = false }) { Text("ביטול") } },
        )
    }
}
