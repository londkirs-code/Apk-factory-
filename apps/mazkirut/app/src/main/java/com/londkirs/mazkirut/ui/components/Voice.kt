package com.londkirs.mazkirut.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.londkirs.mazkirut.ai.AiException
import com.londkirs.mazkirut.ai.Gemini
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.AppSettings
import com.londkirs.mazkirut.data.model.SpeechEngine
import com.londkirs.mazkirut.speech.LocalTranscriber
import com.londkirs.mazkirut.speech.SpeechModel
import com.londkirs.mazkirut.speech.VoiceRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Which engine to use right now, or null if none is ready. */
enum class Engine { LOCAL, GEMINI }

fun pickEngine(context: Context, choice: SpeechEngine): Engine? {
    val local = LocalTranscriber.supported && SpeechModel.installed(context)
    val gemini = Gemini.hasKey(context)
    return when (choice) {
        SpeechEngine.LOCAL -> if (local) Engine.LOCAL else null
        SpeechEngine.GEMINI -> if (gemini) Engine.GEMINI else null
        SpeechEngine.AUTO -> if (local) Engine.LOCAL else if (gemini) Engine.GEMINI else null
    }
}

private fun micAllowed(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

private enum class Phase { SETUP, ASK_MIC, RECORDING, WORKING, RESULT }

/**
 * 🎤: speak, see the words, then add. Works on the phone without internet (downloaded model),
 * or with Gemini over the network.
 */
@Composable
fun VoiceDialog(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onAdd: (String) -> Unit,
    onEdit: (String) -> Unit,
    onDismiss: () -> Unit,
    addLabel: String = "הוספה",
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var engine by remember { mutableStateOf(pickEngine(context, settings.speechEngine)) }
    var phase by remember {
        mutableStateOf(if (engine == null) Phase.SETUP else if (!micAllowed(context)) Phase.ASK_MIC else Phase.RECORDING)
    }
    var text by remember { mutableStateOf("") }
    var level by remember { mutableFloatStateOf(0f) }
    var error by remember { mutableStateOf<String?>(null) }
    var recorder by remember { mutableStateOf<VoiceRecorder?>(null) }
    var session by remember { mutableStateOf<LocalTranscriber.Session?>(null) }
    var wav by remember { mutableStateOf<ByteArray?>(null) }
    var round by remember { mutableIntStateOf(0) }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) phase = Phase.RECORDING else error = "בלי מיקרופון אי אפשר להקליט. אפשר לאשר בהגדרות הטלפון"
    }

    fun sendToGemini(audio: ByteArray) {
        phase = Phase.WORKING
        scope.launch {
            try {
                text = Gemini.transcribe(context, audio)
                error = if (text.isBlank()) "לא נשמע דיבור. אפשר לנסות שוב" else null
            } catch (e: AiException) {
                error = e.message
            }
            phase = Phase.RESULT
        }
    }

    // Recording starts as soon as the engine and the microphone are ready.
    LaunchedEffect(phase, round) {
        if (phase != Phase.RECORDING) return@LaunchedEffect
        text = ""; error = null; wav = null
        val s = if (engine == Engine.LOCAL) withContext(Dispatchers.Default) { LocalTranscriber.get(context)?.newSession() } else null
        if (engine == Engine.LOCAL && s == null) {
            error = "מנוע הדיבור לא נטען בטלפון הזה"
            phase = Phase.SETUP
            return@LaunchedEffect
        }
        session = s
        val r = VoiceRecorder(s)
        recorder = r
        try {
            r.run(onText = { t -> scope.launch { text = t } }, onLevel = { l -> level = l })
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            error = e.message ?: "ההקלטה נכשלה"
            phase = Phase.RESULT
            return@LaunchedEffect
        }
        wav = r.wav()
        if (engine == Engine.LOCAL) {
            text = withContext(Dispatchers.Default) { s?.finish().orEmpty() }
            session = null
            if (text.isBlank()) error = "לא נשמע דיבור. אפשר לנסות שוב"
            phase = Phase.RESULT
        } else {
            sendToGemini(wav!!)
        }
    }
    DisposableEffect(Unit) {
        onDispose { recorder?.stop(); session?.cancel() }
    }

    AlertDialog(
        onDismissRequest = { recorder?.stop(); onDismiss() },
        title = {
            Text(
                when (phase) {
                    Phase.SETUP -> "הוספה בדיבור"
                    Phase.ASK_MIC -> "צריך את המיקרופון"
                    Phase.RECORDING -> "מקשיבה…"
                    Phase.WORKING -> "מתמללת…"
                    Phase.RESULT -> "מה ששמעתי"
                }
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (phase) {
                    Phase.SETUP -> {
                        Text("כדי להקשיב צריך מנוע דיבור. אפשר אחד מהשניים, או את שניהם:", style = MaterialTheme.typography.bodyMedium)
                        SpeechSetup(settings, onUpdate, compact = true)
                        Button(
                            onClick = {
                                engine = pickEngine(context, settings.speechEngine)
                                if (engine != null) phase = if (micAllowed(context)) Phase.RECORDING else Phase.ASK_MIC
                                else error = "עוד אין מנוע מוכן"
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) { Text("להתחיל להקליט") }
                    }
                    Phase.ASK_MIC -> {
                        Text("כדי לשמוע אותך אני צריכה גישה למיקרופון. ההקלטה משמשת רק לתמלול, ולא נשמרת.", style = MaterialTheme.typography.bodyMedium)
                        Button(onClick = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("לאפשר מיקרופון")
                        }
                    }
                    Phase.RECORDING -> {
                        LinearProgressIndicator(progress = { level }, modifier = Modifier.fillMaxWidth())
                        Text(
                            text.ifBlank { if (engine == Engine.GEMINI) "מדברים, ובסוף לוחצים \"סיום\". התמלול ב-Gemini" else "מדברים, והמילים יופיעו כאן" },
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                    Phase.WORKING -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Phase.RESULT -> {
                        OutlinedTextField(text, { text = it }, modifier = Modifier.fillMaxWidth(), label = { Text("אפשר לתקן") })
                        val audio = wav
                        if (engine == Engine.LOCAL && audio != null && Gemini.hasKey(context)) {
                            TextButton(onClick = { sendToGemini(audio) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לשפר עם Gemini") }
                        }
                        TextButton(onClick = { phase = Phase.RECORDING; round++ }, modifier = Modifier.heightIn(min = 48.dp)) { Text("להקליט שוב") }
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
            }
        },
        confirmButton = {
            when (phase) {
                Phase.RECORDING -> Button(onClick = { recorder?.stop() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("סיום") }
                Phase.RESULT -> Row {
                    TextButton(onClick = { onEdit(text) }, enabled = text.isNotBlank()) { Text("לעריכה") }
                    Button(onClick = { onAdd(text) }, enabled = text.isNotBlank(), modifier = Modifier.heightIn(min = 48.dp)) { Text(addLabel) }
                }
                else -> Unit
            }
        },
        dismissButton = { TextButton(onClick = { recorder?.stop(); onDismiss() }) { Text("ביטול") } },
    )
}

/** Speech engine choice, the offline model and the Gemini key. Used in settings and in the 🎤 window. */
@Composable
fun SpeechSetup(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit, compact: Boolean = false) {
    val context = LocalContext.current
    val app = context.app
    val scope = rememberCoroutineScope()
    val modelState by SpeechModel.state.collectAsState()
    var installed by remember(modelState) { mutableStateOf(SpeechModel.installed(context)) }
    var importing by remember { mutableStateOf(false) }
    val pickZip = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importing = true
            app.scope.launch {
                SpeechModel.importZip(context, uri)
                withContext(Dispatchers.Main) { importing = false; installed = SpeechModel.installed(context) }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!compact) {
            SectionHeader("מי מתמלל")
            Column(Modifier.selectableGroup()) {
                SpeechEngine.entries.forEach { e ->
                    RadioRow(e.label, settings.speechEngine == e, { onUpdate { it.copy(speechEngine = e) } }, detail = e.description)
                }
            }
        }

        SectionHeader("בטלפון, בלי אינטרנט")
        when {
            !LocalTranscriber.supported -> Text("הטלפון הזה לא תומך במנוע המקומי (צריך מעבד 64 ביט מסוג ARM). אפשר להשתמש ב-Gemini.", style = MaterialTheme.typography.bodyMedium)
            installed -> {
                Text("המודל מותקן ✓ (${SpeechModel.sizeOnDiskMb(context)}MB)", style = MaterialTheme.typography.bodyMedium)
                if (!compact) OutlinedButton(onClick = { SpeechModel.delete(context); installed = false }, modifier = Modifier.heightIn(min = 48.dp)) { Text("למחוק את המודל") }
            }
            else -> {
                when (val s = modelState) {
                    is SpeechModel.State.Downloading -> {
                        LinearProgressIndicator(progress = { s.progress }, modifier = Modifier.fillMaxWidth())
                        Text("מורידה… ${(s.progress * 100).toInt()}%", modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                        TextButton(onClick = { SpeechModel.cancel() }) { Text("לעצור") }
                    }
                    else -> {
                        Text("מודל עברי פתוח של ivrit.ai, בערך ${SpeechModel.SIZE_MB}MB, פעם אחת." + if (!SpeechModel.onWifi(context)) " כרגע אין Wi-Fi: ההורדה תהיה מחבילת הגלישה." else "", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { SpeechModel.download(context, app.scope) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("להוריד") }
                            OutlinedButton(onClick = { pickZip.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }, enabled = !importing, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text(if (importing) "טוענת…" else "לטעון קובץ מהטלפון")
                            }
                        }
                        if (s is SpeechModel.State.Failed) Text(s.message, color = MaterialTheme.colorScheme.error)
                        if (!compact) Text("קובץ zip עם ארבעת הקבצים: encoder.int8.onnx, decoder.int8.onnx, joiner.int8.onnx, tokens.txt", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        SectionHeader("Gemini ברשת")
        var key by remember { mutableStateOf("") }
        var has by remember { mutableStateOf(Gemini.hasKey(context)) }
        var status by remember { mutableStateOf<String?>(null) }
        if (has) {
            Text("יש מפתח ✓", style = MaterialTheme.typography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    status = "בודקת…"
                    scope.launch { status = try { Gemini.test(context); "המפתח עובד ✓" } catch (e: AiException) { e.message } }
                }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לבדוק") }
                TextButton(onClick = { Gemini.setKey(context, null); has = false; status = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text("להסיר מפתח") }
            }
        } else {
            Text("מפתח חינמי מ-Google AI Studio (aistudio.google.com ← Get API key). המפתח נשמר רק בטלפון ולא נכנס לגיבוי.", style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                key, { key = it.trim() }, label = { Text("מפתח Gemini") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = {
                Gemini.setKey(context, key); has = true; key = ""
                status = "בודקת…"
                scope.launch { status = try { Gemini.test(context); "המפתח עובד ✓" } catch (e: AiException) { e.message } }
            }, enabled = key.length > 10, modifier = Modifier.heightIn(min = 48.dp)) { Text("לשמור ולבדוק") }
        }
        status?.let { Text(it, modifier = Modifier.padding(top = 2.dp).semantics { liveRegion = LiveRegionMode.Polite }) }
        if (!compact) Text(SpeechModel.CREDIT, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
