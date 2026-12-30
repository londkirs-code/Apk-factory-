package com.londkirs.mazkirut.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.Task
import kotlinx.coroutines.delay

/** "אווירת עבודה": one step, a countdown, and the app's reminders stay quiet until the end. */
@Composable
fun FocusScreen(step: Task, until: Long, onDone: () -> Unit, onMore: () -> Unit, onStop: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(until) {
        while (System.currentTimeMillis() < until) { delay(1000); now = System.currentTimeMillis() }
        now = System.currentTimeMillis()
    }
    BackHandler(onBack = onStop)
    val left = ((until - now) / 1000).coerceAtLeast(0)
    val over = left == 0L
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text("אווירת עבודה", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(step.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            if (!over) {
                Text(
                    "%02d:%02d".format(left / 60, left % 60),
                    style = MaterialTheme.typography.displayLarge,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                Text("התזכורות של האפליקציה שקטות עד הסוף. רק אתה והשלב הזה.", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                OutlinedButton(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("סיימתי את השלב") }
                TextButton(onClick = onStop, modifier = Modifier.heightIn(min = 48.dp)) { Text("עצירה, אחר כך") }
            } else {
                Text("הזמן נגמר. איך הלך?", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("השלב בוצע") }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onMore, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("עוד 25 דק'") }
                TextButton(onClick = onStop, modifier = Modifier.heightIn(min = 48.dp)) { Text("עצירה, אחר כך") }
            }
        }
    }
}
