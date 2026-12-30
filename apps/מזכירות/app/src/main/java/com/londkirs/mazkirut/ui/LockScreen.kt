package com.londkirs.mazkirut.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.util.PinLock
import kotlinx.coroutines.delay

/** A digit pad. Used to unlock the app and to set a new code. */
@Composable
fun PinPad(title: String, message: String?, onEnter: (String) -> Unit, footer: @Composable () -> Unit = {}) {
    var pin by remember { mutableStateOf("") }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(
                "●".repeat(pin.length).ifEmpty { " " },
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(vertical = 12.dp).semantics { contentDescription = "הוקשו ${pin.length} ספרות" },
            )
            if (message != null) {
                Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
            Spacer(Modifier.height(12.dp))
            listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", "✓")).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                    row.forEach { key ->
                        when (key) {
                            "⌫" -> IconButton(onClick = { pin = pin.dropLast(1) }, modifier = Modifier.size(72.dp)) {
                                Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = "מחיקת ספרה")
                            }
                            "✓" -> FilledTonalButton(
                                onClick = { if (pin.length >= 4) { onEnter(pin); pin = "" } },
                                enabled = pin.length >= 4,
                                modifier = Modifier.size(72.dp),
                            ) { Text("אישור") }
                            else -> FilledTonalButton(
                                onClick = { if (pin.length < 8) pin += key },
                                modifier = Modifier.size(72.dp),
                            ) { Text(key, style = MaterialTheme.typography.titleLarge) }
                        }
                    }
                }
            }
            footer()
        }
    }
}

/** Shown over the app when it is locked. Reminders keep coming while it is locked. */
@Composable
fun LockScreen(salt: String, hash: String, onUnlock: () -> Unit) {
    var failures by remember { mutableIntStateOf(0) }
    var waitUntil by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(waitUntil) { while (System.currentTimeMillis() < waitUntil) { delay(1000); now = System.currentTimeMillis() } }
    val waiting = now < waitUntil
    PinPad(
        title = "צועדים ביחד · האפליקציה נעולה",
        message = when {
            waiting -> "יותר מדי ניסיונות. אפשר לנסות שוב בעוד ${(waitUntil - now) / 1000 + 1} שניות"
            failures > 0 -> "קוד שגוי"
            else -> null
        },
        onEnter = { pin ->
            if (System.currentTimeMillis() < waitUntil) return@PinPad
            if (PinLock.matches(pin, salt, hash)) onUnlock()
            else {
                failures++
                val w = PinLock.waitSeconds(failures)
                if (w > 0) { waitUntil = System.currentTimeMillis() + w * 1000L; now = System.currentTimeMillis() }
            }
        },
    )
}

/** Choose a new code: twice, to be sure. */
@Composable
fun SetPinScreen(onSet: (String) -> Unit, onCancel: () -> Unit) {
    var first by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    PinPad(
        title = if (first == null) "קוד חדש (4 עד 8 ספרות)" else "שוב, לאישור",
        message = message,
        onEnter = { pin ->
            if (first == null) { first = pin; message = null }
            else if (first == pin) onSet(pin)
            else { first = null; message = "הקודים לא זהים. מתחילים מחדש" }
        },
        footer = { TextButton(onClick = onCancel, modifier = Modifier.padding(top = 12.dp)) { Text("ביטול") } },
    )
}
