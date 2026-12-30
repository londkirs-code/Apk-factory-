package com.londkirs.mazkirut.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.Tool

private data class Slide(val emoji: String, val title: String, val lines: List<String>)

private val slides = listOf(
    Slide("👋", "ברוכים הבאים לצועדים ביחד", listOf("לא רק לזכור: להתחיל, לבצע ולחזור למסלול.", "הכל נשמר בטלפון שלך.")),
    Slide("⌨️", "פשוט כותבים.", listOf("שורה אחת ואנטר, והמשימה נשמרת.", "\"מחר 17:30\" או \"כל ראשון ב־8\" מובנים לבד.")),
    Slide("⏰", "אני חוזר בזמן הנכון.", listOf("התראה רגילה, ומסך מלא למה שדחוף.", "ואחר כך: \"ביצעת כבר?\"", "אתה קובע כמה אני מתערב: חלש, בינוני או חזק.")),
    Slide("🗂️", "מגירה לכל השאר.", listOf("רשימת קניות לפי מחלקות.", "חובות קטנים, ומה להגיד למי.")),
    Slide("🌱", "יעדים.", listOf("הרגלים עם רצף ועידוד.", "פרויקטים גדולים, צעד אחרי צעד.", "סדר יום, והתקדמות שבועית.")),
    Slide("🕯️", "שקט כשצריך.", listOf("שבת וחג בלי הפרעות, וזמני היום.", "שעות שקט, ונעילה בקוד.")),
)

/** First run: a few short slides, what to turn on, and the one permission that matters. */
@Composable
fun OnboardingScreen(onDone: (Set<String>) -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    var tools by remember { mutableStateOf(Tool.entries.map { it.name }.toSet()) }
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onDone(tools) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (step < slides.size) {
                val s = slides[step]
                Text(s.emoji, style = MaterialTheme.typography.displayMedium)
                Spacer(Modifier.height(12.dp))
                Text(s.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(12.dp))
                s.lines.forEach { Text(it, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center) }
                Spacer(Modifier.height(28.dp))
                Text("${step + 1} מתוך ${slides.size + 1}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { step++ }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("המשך") }
                TextButton(onClick = { step = slides.size }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לדלג") }
            } else {
                Text("במה אני יכול לעזור לך?", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                Text("סמן מה מתאים. אפשר לשנות תמיד בהגדרות, ב\"כלים נוספים\".", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Tool.entries.forEach { t ->
                    val on = t.name in tools
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).toggleable(on, role = Role.Checkbox) { tools = if (it) tools + t.name else tools - t.name },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(on, onCheckedChange = null)
                        Column(Modifier.padding(start = 8.dp)) {
                            Text(t.label, style = MaterialTheme.typography.bodyLarge)
                            Text(t.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { if (Build.VERSION.SDK_INT >= 33) notify.launch(Manifest.permission.POST_NOTIFICATIONS) else onDone(tools) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text("מתחילים") }
                Text("כדי להזכיר לך בזמן, אבקש אישור להתראות.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
