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
import com.londkirs.mazkirut.speech.VoiceRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun micAllowed(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

private enum class Phase { SETUP, ASK_MIC, RECORDING, WORKING, RESULT }

/**
 * 🎤: speak, then Gemini writes the words; fix them if needed, then add.
 * There is no speech engine inside the app, to keep it light.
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
    var phase by remember {
        mutableStateOf(if (!Gemini.hasKey(context)) Phase.SETUP else if (!micAllowed(context)) Phase.ASK_MIC else Phase.RECORDING)
    }
    var text by remember { mutableStateOf("") }
    var level by remember { mutableFloatStateOf(0f) }
    var error by remember { mutableStateOf<String?>(null) }
    var recorder by remember { mutableStateOf<VoiceRecorder?>(null) }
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

    // Recording starts as soon as there is a key and the microphone is allowed.
    LaunchedEffect(phase, round) {
        if (phase != Phase.RECORDING) return@LaunchedEffect
        text = ""; error = null; wav = null
        val r = VoiceRecorder()
        recorder = r
        try {
            r.run(onLevel = { l -> level = l })
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            error = e.message ?: "ההקלטה נכשלה"
            phase = Phase.RESULT
            return@LaunchedEffect
        }
        val audio = r.wav()
        wav = audio
        sendToGemini(audio)
    }
    DisposableEffect(Unit) {
        onDispose { recorder?.stop() }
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
                        Text("ההקלטה מתומללת ב-Gemini, עם מפתח שלך. אין מנוע דיבור בתוך האפליקציה, כדי שתישאר קלה.", style = MaterialTheme.typography.bodyMedium)
                        SpeechSetup(settings, onUpdate, compact = true)
                        Button(
                            onClick = {
                                if (Gemini.hasKey(context)) phase = if (micAllowed(context)) Phase.RECORDING else Phase.ASK_MIC
                                else error = "צריך קודם לשמור מפתח"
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
                            "מדברים, ובסוף לוחצים \"סיום\". התמלול ב-Gemini",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                    Phase.WORKING -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Phase.RESULT -> {
                        OutlinedTextField(text, { text = it }, modifier = Modifier.fillMaxWidth(), label = { Text("אפשר לתקן") })
                        val audio = wav
                        if (audio != null && error != null) {
                            TextButton(onClick = { sendToGemini(audio) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לנסות שוב לתמלל") }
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

/** The Gemini key, used for speech, "לפרוק", the coach and project planning. */
@Composable
fun SpeechSetup(settings: AppSettings, onUpdate: ((AppSettings) -> AppSettings) -> Unit, compact: Boolean = false) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!compact) Text(
            "Gemini מתמלל הקלטות, מבין את \"לפרוק\", משוחח במאמן ומתכנן פרויקטים. בלי מפתח הכל עובד בטלפון, רק בלי דיבור ובהבנה פשוטה יותר.",
            style = MaterialTheme.typography.bodyMedium,
        )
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
    }
}
