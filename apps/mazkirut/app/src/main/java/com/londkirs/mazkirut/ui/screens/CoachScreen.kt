package com.londkirs.mazkirut.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.AppSettings
import com.londkirs.mazkirut.ui.components.VoiceDialog
import com.londkirs.mazkirut.util.Format
import kotlinx.coroutines.launch

/** "המאמן": a short chat about habits and small steps, with instant answers about the day. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoachScreen(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit, contentPadding: PaddingValues) {
    val context = LocalContext.current
    val app = context.app
    val scope = rememberCoroutineScope()
    val messages by app.coach.messages.collectAsState()
    var input by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var voice by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size) }

    fun send(text: String) {
        if (text.isBlank() || busy) return
        busy = true
        input = ""
        app.scope.launch {
            app.coach.send(text)
            scope.launch { busy = false }
        }
    }

    Column(Modifier.fillMaxSize().padding(contentPadding)) {
        LazyColumn(Modifier.weight(1f).padding(horizontal = 12.dp), state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("אפשר לשאול, לספר מה קשה, או לבקש \"תזכיר לי…\". צעד קטן בכל פעם.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("מה יש לי היום?", "מה הבא?", "מה צריך לקנות?", "מי חייב לי?", "מתי שבת?", "קשה לי להתחיל").forEach { q ->
                            AssistChip(onClick = { send(q) }, label = { Text(q) })
                        }
                    }
                }
            }
            itemsIndexed(messages) { index, m ->
                Box(Modifier.fillMaxWidth(), contentAlignment = if (m.fromUser) Alignment.CenterStart else Alignment.CenterEnd) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (m.fromUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.widthIn(max = 320.dp),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(m.text, style = MaterialTheme.typography.bodyLarge)
                            if (m.help) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1201"))) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("ער\"ן 1201") }
                                    OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sahar.org.il"))) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("סה\"ר בצ'אט") }
                                    OutlinedButton(onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:101"))) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("מד\"א 101") }
                                }
                            }
                            m.proposal?.let { p ->
                                val label = "🌱 ${p.title}" + (p.time?.let { " · " + Format.time(it) } ?: "")
                                when (m.proposalState) {
                                    "PENDING" -> {
                                        Text(label, style = MaterialTheme.typography.titleSmall)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Button(onClick = { app.scope.launch { app.coach.accept(index) } }, modifier = Modifier.heightIn(min = 48.dp)) { Text("להוסיף הרגל") }
                                            TextButton(onClick = { app.coach.dismiss(index) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לא עכשיו") }
                                        }
                                    }
                                    "ACCEPTED" -> Text("$label ✓", style = MaterialTheme.typography.bodyMedium)
                                    else -> Unit
                                }
                            }
                        }
                    }
                }
            }
            item {
                if (messages.isNotEmpty()) TextButton(onClick = { app.coach.clear() }) { Text("לנקות את השיחה") }
            }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { voice = true }) { Icon(Icons.Outlined.Mic, contentDescription = "לדבר עם המאמן") }
            OutlinedTextField(
                input, { input = it }, modifier = Modifier.weight(1f), placeholder = { Text("מה על הלב?") }, maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send), keyboardActions = KeyboardActions(onSend = { send(input) }),
            )
            IconButton(onClick = { send(input) }, enabled = input.isNotBlank() && !busy) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "שליחה")
            }
        }
    }
    if (voice) {
        VoiceDialog(
            settings = settings, onUpdate = onUpdate,
            onAdd = { spoken -> voice = false; send(spoken) },
            onEdit = { spoken -> voice = false; input = spoken },
            onDismiss = { voice = false }, addLabel = "שליחה",
        )
    }
}
