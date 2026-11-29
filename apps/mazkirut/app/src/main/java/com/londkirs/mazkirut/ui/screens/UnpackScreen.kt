package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.ai.Gemini
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.AppSettings
import com.londkirs.mazkirut.data.model.Draft
import com.londkirs.mazkirut.data.repository.UnpackResult
import com.londkirs.mazkirut.ui.components.SectionHeader
import com.londkirs.mazkirut.ui.components.VoiceDialog
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.ItemType
import com.londkirs.mazkirut.util.UnpackItem
import kotlinx.coroutines.launch

/** How an item will look in a sentence: "🛒 חלב", "✅ להתקשר לרופא · מחר 10:00". */
fun describe(item: UnpackItem): String {
    val due = listOfNotNull(item.dueDate?.let { Format.date(it) }, item.dueTime?.let { Format.time(it) }).joinToString(" ")
    val who = item.person.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
    val amount = item.amount?.let { " · " + (if (it < 0) "אני חייב ${-it}" else "חייב לי $it") }.orEmpty()
    val rep = if (item.type == ItemType.REPEAT && item.repeatTimes.isNotEmpty()) " · " + item.repeatTimes.joinToString(", ") { Format.time(it) } else ""
    return "${item.type.emoji} ${item.title}${if (due.isNotEmpty()) " · $due" else ""}$who$amount$rep"
}

/**
 * "לפרוק": say or write everything that is on your mind; it becomes tasks, shopping, notes about people,
 * habits and projects. What is clear is saved at once; what is not waits in "לבדיקה".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnpackScreen(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit, contentPadding: PaddingValues) {
    val context = LocalContext.current
    val app = context.app
    val scope = rememberCoroutineScope()
    val drafts by app.unpack.drafts.collectAsState(initial = emptyList())
    val misses by app.unpack.misses.collectAsState(initial = emptyList())
    var text by rememberSaveable { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<UnpackResult?>(null) }
    var voice by remember { mutableStateOf(false) }
    var misheard by remember { mutableStateOf(false) }
    var showLog by rememberSaveable { mutableStateOf(false) }

    fun go(input: String) {
        if (input.isBlank() || working) return
        working = true
        app.scope.launch {
            val r = app.unpack.process(input)
            scope.launch { result = r; working = false; text = "" }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("מה בראש? לפרוק הכל, ואני אסדר", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp).semantics { heading() })
        OutlinedTextField(
            text, { text = it }, modifier = Modifier.fillMaxWidth(), minLines = 4,
            placeholder = { Text("למשל: להתקשר לרופא מחר בעשר, לקנות חלב וביצים, משה חייב לי 50, רעיון: טיול בחנוכה") },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = { go(text) }, enabled = text.isNotBlank() && !working, modifier = Modifier.heightIn(min = 48.dp)) { Text("לסדר") }
            FilledTonalIconButton(onClick = { voice = true }, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(Icons.Outlined.Mic, contentDescription = "לפרוק בדיבור")
            }
            Text(
                if (Gemini.hasKey(context)) "Gemini יבין" else "יובן בטלפון. עם מפתח Gemini ההבנה עשירה יותר",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (working) LinearProgressIndicator(Modifier.fillMaxWidth())

        result?.let { r ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp).semantics { liveRegion = LiveRegionMode.Polite }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        when {
                            r.saved.isEmpty() && r.toReview == 0 -> "לא מצאתי מה לשמור"
                            r.saved.isEmpty() -> "הכל מחכה לבדיקה למטה"
                            else -> "נשמרו ${r.saved.size}" + if (r.toReview > 0) ", ${r.toReview} לבדיקה" else ""
                        },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    r.saved.forEach { Text(describe(it), style = MaterialTheme.typography.bodyMedium) }
                    r.note?.let { Text("$it. הבנתי בטלפון במקום.", style = MaterialTheme.typography.bodySmall) }
                    TextButton(onClick = { result = null }) { Text("סגירה") }
                }
            }
        }

        if (drafts.isNotEmpty()) {
            SectionHeader("לבדיקה (${drafts.size})", trailing = {
                TextButton(onClick = { app.scope.launch { app.unpack.approveAll(drafts) } }) { Text("לשמור הכל") }
            })
            drafts.forEach { d -> DraftCard(d) }
        }

        SectionHeader("מילים שלי")
        Text("שמות ומילים שחוזרים אצלך. הם עוזרים לשמוע ולהבין נכון.", style = MaterialTheme.typography.bodySmall)
        var words by remember(settings.personalWords) { mutableStateOf(settings.personalWords) }
        OutlinedTextField(
            words, { words = it }, modifier = Modifier.fillMaxWidth(), label = { Text("מופרדות בפסיק") },
            placeholder = { Text("אורי, מכבי רחובות, הפרויקט של שירה") },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onUpdate { it.copy(personalWords = words.trim()) } }, enabled = words.trim() != settings.personalWords, modifier = Modifier.heightIn(min = 48.dp)) { Text("לשמור מילים") }
            TextButton(onClick = { misheard = true }, modifier = Modifier.heightIn(min = 48.dp)) { Text("שמע לא נכון…") }
            TextButton(onClick = { showLog = !showLog }, modifier = Modifier.heightIn(min = 48.dp)) { Text(if (showLog) "להסתיר יומן" else "יומן פספוסים (${misses.size})") }
        }
        if (showLog) {
            if (misses.isEmpty()) Text("עוד אין פספוסים", style = MaterialTheme.typography.bodyMedium)
            misses.forEach { m ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        (if (m.kind == "HEARD") "👂 " else "🤔 ") + m.got + if (m.meant.isNotBlank()) " ← ${m.meant}" else "",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { app.scope.launch { app.unpack.deleteMiss(m) } }) { Text("מחיקה") }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (voice) {
        VoiceDialog(
            settings = settings, onUpdate = onUpdate,
            onAdd = { spoken -> voice = false; go(spoken) },
            onEdit = { spoken -> voice = false; text = listOf(text, spoken).filter { it.isNotBlank() }.joinToString("\n") },
            onDismiss = { voice = false },
            addLabel = "לסדר",
        )
    }
    if (misheard) {
        var got by remember { mutableStateOf("") }
        var meant by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { misheard = false },
            title = { Text("שמע לא נכון") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(got, { got = it }, label = { Text("מה נכתב") }, singleLine = true)
                    OutlinedTextField(meant, { meant = it }, label = { Text("מה אמרתי") }, singleLine = true)
                    Text("המילה הנכונה תיכנס ל\"מילים שלי\".", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = { app.scope.launch { app.unpack.misheard(got, meant) }; misheard = false }, enabled = got.isNotBlank() && meant.isNotBlank()) { Text("לשמור") }
            },
            dismissButton = { TextButton(onClick = { misheard = false }) { Text("ביטול") } },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DraftCard(d: Draft) {
    val app = LocalContext.current.app
    val item = d.toItem()
    var editing by remember { mutableStateOf(false) }
    var title by remember(d.title) { mutableStateOf(d.title) }
    var typeMenu by remember { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { typeMenu = true }) { Text("${item.type.emoji} ${item.type.label} ▾") }
                DropdownMenu(typeMenu, { typeMenu = false }) {
                    ItemType.entries.forEach { t ->
                        DropdownMenuItem(text = { Text("${t.emoji} ${t.label}") }, onClick = {
                            typeMenu = false
                            app.scope.launch { app.unpack.update(d.copy(type = t.name)) }
                        })
                    }
                }
                item.altType?.takeIf { it != item.type }?.let { alt ->
                    TextButton(onClick = { app.scope.launch { app.unpack.update(d.copy(type = alt.name, altType = item.type.name)) } }) {
                        Text("אולי ${alt.emoji} ${alt.label}?")
                    }
                }
            }
            if (editing) {
                OutlinedTextField(title, { title = it }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            } else {
                Text(describe(item).removePrefix(item.type.emoji).trim(), style = MaterialTheme.typography.bodyLarge)
            }
            d.question?.let { Text("❓ $it", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(onClick = {
                    app.scope.launch { app.unpack.approve(d, item.copy(title = title.trim().ifEmpty { item.title })) }
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לשמור") }
                TextButton(onClick = { editing = !editing }, modifier = Modifier.heightIn(min = 48.dp)) { Text(if (editing) "סיום עריכה" else "לתקן") }
                TextButton(onClick = { app.scope.launch { app.unpack.drop(d) } }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לא צריך") }
                TextButton(onClick = { app.scope.launch { app.unpack.misunderstood(d) } }, modifier = Modifier.heightIn(min = 48.dp)) { Text("הבין לא נכון") }
            }
        }
    }
}
