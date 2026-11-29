package com.londkirs.mazkirut.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.DrawerItem
import com.londkirs.mazkirut.data.model.DrawerSection
import com.londkirs.mazkirut.data.model.ListKind
import com.londkirs.mazkirut.data.model.TaskList
import com.londkirs.mazkirut.ui.components.EmptyState
import com.londkirs.mazkirut.ui.components.SectionHeader
import com.londkirs.mazkirut.ui.components.TaskImageEditor
import com.londkirs.mazkirut.ui.components.TaskImages
import java.text.DecimalFormat

private val money = DecimalFormat("#,##0.##")
fun shekels(v: Double) = "₪" + money.format(kotlin.math.abs(v))

/** The drawer: what to tell people, small debts, orders on the way, ideas and info. */
@Composable
fun DrawerScreen(
    items: List<DrawerItem>,
    shoppingLists: List<TaskList>,
    section: DrawerSection?,
    onSection: (DrawerSection?) -> Unit,
    onOpenList: (Long) -> Unit,
    onToggle: (DrawerItem) -> Unit,
    onSave: (DrawerItem) -> Unit,
    onDelete: (DrawerItem) -> Unit,
    onClearDone: (DrawerSection) -> Unit,
    contentPadding: PaddingValues,
) {
    var editing by remember { mutableStateOf<DrawerItem?>(null) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = contentPadding) {
        item(key = "chips") {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(section == null, { onSection(null) }, label = { Text("🛒 קניות") }, modifier = Modifier.heightIn(min = 48.dp))
                DrawerSection.entries.forEach { s ->
                    val count = items.count { it.section == s.name && !it.done }
                    FilterChip(section == s, { onSection(s) }, label = { Text("${s.emoji} ${s.label}" + if (count > 0) " · $count" else "") }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }
        }
        if (section == null) {
            val lists = shoppingLists.filter { it.listKind == ListKind.SHOPPING }
            if (lists.isEmpty()) {
                item(key = "noshop") {
                    EmptyState(Icons.Outlined.Inbox, "אין עדיין רשימת קניות", "בלשונית \"משימות\" ← \"רשימה חדשה\" ← רשימת קניות. היא מסתדרת לפי מחלקות בסופר.")
                }
            }
            items(lists, key = { "l-${it.id}" }) { l ->
                Card(onClick = { onOpenList(l.id) }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text("🛒 ${l.name}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(16.dp))
                }
            }
            return@LazyColumn
        }
        val inSection = items.filter { it.section == section.name }
        val open = inSection.filter { !it.done }
        val done = inSection.filter { it.done }
        if (section == DrawerSection.DEBT && inSection.isNotEmpty()) {
            item(key = "sum") {
                val owedToMe = open.filter { (it.amount ?: 0.0) > 0 }.sumOf { it.amount ?: 0.0 }
                val iOwe = open.filter { (it.amount ?: 0.0) < 0 }.sumOf { -(it.amount ?: 0.0) }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("חייבים לי ${shekels(owedToMe)}", style = MaterialTheme.typography.titleMedium)
                        Text("אני חייב ${shekels(iOwe)}", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
        if (inSection.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    Icons.Outlined.Inbox, section.label,
                    when (section) {
                        DrawerSection.PEOPLE -> "\"להגיד למשה על החתונה\": יופיע כאן, וגם כשמשה יתקשר (אם הדלקת את כרטיס השיחה)."
                        DrawerSection.DEBT -> "\"משה חייב לי 50\" או \"אני חייב לדני 100\": מי חייב למי וכמה."
                        DrawerSection.ORDER -> "\"הזמנתי נעליים מאלי אקספרס\": יופיע כאן עד שזה מגיע."
                        DrawerSection.IDEA -> "רעיונות ומחשבות שאין מה לעשות איתם עכשיו."
                        DrawerSection.INFO -> "קודים, מספרים, מידות ותמונות: מה שרוצים למצוא אחר כך."
                    },
                )
            }
        }
        if (section == DrawerSection.PEOPLE) {
            open.groupBy { it.person.ifBlank { "בלי שם" } }.forEach { (person, list) ->
                item(key = "p-$person") { SectionHeader(person) }
                items(list, key = { it.id }) { DrawerRow(it, section, onToggle, { editing = it }) }
            }
        } else {
            items(open, key = { it.id }) { DrawerRow(it, section, onToggle, { editing = it }) }
        }
        if (done.isNotEmpty()) {
            item(key = "done-h") {
                SectionHeader(
                    when (section) { DrawerSection.ORDER -> "הגיעו · ${done.size}"; DrawerSection.DEBT -> "שולמו · ${done.size}"; DrawerSection.PEOPLE -> "נאמרו · ${done.size}"; else -> "בארכיון · ${done.size}" }
                ) { TextButton(onClick = { onClearDone(section) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לנקות") } }
            }
            items(done, key = { it.id }) { DrawerRow(it, section, onToggle, { editing = it }) }
        }
    }
    editing?.let { item ->
        DrawerEditor(item, onSave = { onSave(it); editing = null }, onDelete = { onDelete(item); editing = null }, onDismiss = { editing = null })
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerRow(item: DrawerItem, section: DrawerSection, onToggle: (DrawerItem) -> Unit, onEdit: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val title = when (section) {
        DrawerSection.DEBT -> {
            val amount = item.amount?.let { shekels(it) } ?: ""
            (if ((item.amount ?: 0.0) >= 0) "${item.person} חייב לי $amount" else "אני חייב ל${item.person} $amount") +
                if (item.text.isNotBlank()) " · ${item.text}" else ""
        }
        DrawerSection.ORDER -> item.text + if (item.person.isNotBlank()) " · מ${item.person}" else ""
        else -> item.text
    }
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).combinedClickable(
            onClick = onEdit, onClickLabel = "עריכה",
            onLongClick = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, title)
                context.startActivity(Intent.createChooser(send, "שיתוף").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }, onLongClickLabel = "שיתוף",
        ),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (section != DrawerSection.IDEA && section != DrawerSection.INFO) {
                val verb = when (section) { DrawerSection.ORDER -> "הגיע"; DrawerSection.DEBT -> "שולם"; else -> "נאמר" }
                Checkbox(item.done, { onToggle(item) }, modifier = Modifier.semantics { contentDescription = "$verb: $title" })
            } else androidx.compose.foundation.layout.Spacer(Modifier.padding(start = 12.dp))
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = if (item.done) colors.onSurfaceVariant else colors.onSurface)
                item.imagePath?.let { path ->
                    TaskImages.load(path, 600)?.let { b ->
                        Image(b.asImageBitmap(), contentDescription = "תמונה שמורה", contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 140.dp).padding(top = 6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerEditor(initial: DrawerItem, onSave: (DrawerItem) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    var item by remember { mutableStateOf(initial) }
    var amountText by remember { mutableStateOf(initial.amount?.let { money.format(kotlin.math.abs(it)) } ?: "") }
    var iOwe by remember { mutableStateOf((initial.amount ?: 0.0) < 0) }
    val section = DrawerSection.from(item.section)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${section.emoji} ${section.label}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (section == DrawerSection.PEOPLE || section == DrawerSection.DEBT || section == DrawerSection.ORDER) {
                    OutlinedTextField(item.person, { item = item.copy(person = it) },
                        label = { Text(if (section == DrawerSection.ORDER) "מאיפה (לא חובה)" else "מי") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                if (section == DrawerSection.DEBT) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(!iOwe, { iOwe = false }, label = { Text("חייב לי") }, modifier = Modifier.heightIn(min = 48.dp))
                        FilterChip(iOwe, { iOwe = true }, label = { Text("אני חייב") }, modifier = Modifier.heightIn(min = 48.dp))
                    }
                    OutlinedTextField(amountText, { amountText = it }, label = { Text("סכום ₪") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                OutlinedTextField(item.text, { item = item.copy(text = it) },
                    label = { Text(when (section) { DrawerSection.PEOPLE -> "מה להגיד לו"; DrawerSection.DEBT -> "על מה (לא חובה)"; DrawerSection.ORDER -> "מה הוזמן"; DrawerSection.IDEA -> "רעיון"; DrawerSection.INFO -> "מה לשמור" }) },
                    modifier = Modifier.fillMaxWidth())
                if (section == DrawerSection.INFO || item.imagePath != null) TaskImageEditor(item.imagePath) { item = item.copy(imagePath = it) }
                if (initial.id != 0L) TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) { Text("מחיקה", color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val a = amountText.replace(",", "").toDoubleOrNull()
                onSave(item.copy(amount = a?.let { if (iOwe) -it else it }))
            }) { Text("שמירה") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } },
    )
}
