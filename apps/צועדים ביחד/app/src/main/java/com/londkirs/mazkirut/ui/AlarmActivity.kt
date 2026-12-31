package com.londkirs.mazkirut.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.londkirs.mazkirut.alarm.AlarmRinger
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.alarm.ReminderScheduler
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.ui.theme.MazkirutTheme
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.withHebrew
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

private enum class Mode { MAIN, SNOOZE, PICK_TIME, STUCK, SMALL_STEP, NOT_IMPORTANT }

/**
 * Full-screen reminder, shown over the lock screen for "מסך מלא" and "שעון מעורר".
 * Also opened from the app in "אני תקוע" mode for a task that keeps being put off.
 */
class AlarmActivity : ComponentActivity() {
    private var task by mutableStateOf<Task?>(null)
    private var taskId = -1L\n    private var userAlarmId = -1L
    private var fallbackTitle by mutableStateOf("")
    private var type by mutableStateOf(AlertType.FULL_SCREEN)
    private var mode by mutableStateOf(Mode.MAIN)
    private var bestHour by mutableStateOf<Int?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withHebrew())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT < 27) {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        readIntent(intent)
        setContent {
            val settings by app.settings.flow.collectAsStateWithLifecycle()
            var flashing by remember { mutableStateOf(true) }
            var muted by remember { mutableStateOf(false) }
            MazkirutTheme(settings) {
                BackHandler(enabled = mode != Mode.MAIN) { mode = Mode.MAIN }
                val flash = flashing && settings.flashOnSilent && AlarmRinger.silentRinging
                val transition = rememberInfiniteTransition(label = "flash")
                val flashColor by transition.animateColor(
                    initialValue = MaterialTheme.colorScheme.background,
                    targetValue = MaterialTheme.colorScheme.primaryContainer,
                    animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
                    label = "flashColor",
                )
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = if (flash) flashColor else MaterialTheme.colorScheme.background,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Header()
                        Spacer(Modifier.height(28.dp))
                        when (mode) {
                            Mode.MAIN -> MainButtons(
                                ringing = AlarmRinger.isRinging && !muted,
                                flash = flash,
                                onMute = { AlarmRinger.stop(); muted = true },
                                onStopFlash = { flashing = false },
                            )
                            Mode.SNOOZE -> SnoozeButtons()
                            Mode.PICK_TIME -> PickTime()
                            Mode.STUCK -> StuckButtons()
                            Mode.SMALL_STEP -> SmallStep()
                            Mode.NOT_IMPORTANT -> NotImportant()
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
    }

    private fun readIntent(intent: Intent) {
        taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1L)\n        userAlarmId = intent.getLongExtra("userAlarmId", -1L)
        fallbackTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        type = AlertType.from(intent.getStringExtra(EXTRA_TYPE))
        mode = if (intent.getBooleanExtra(EXTRA_STUCK, false)) Mode.STUCK else Mode.MAIN
        task = null
        if (taskId > 0) {
            lifecycleScope.launch {
                task = app.repository.getTask(taskId)
                bestHour = app.repository.bestHour()
            }
        }
    }

    private val isTest get() = taskId < 0

    /** Any answer: stop the sound, remove the notification, stop ringing again. */
    private fun answer(block: suspend () -> Unit) {
        Notifications.cancel(this, if (userAlarmId > 0) userAlarmId.toInt() else Notifications.notificationId(taskId))
        if (isTest) { finish(); return }
        ReminderScheduler(this).cancelRepeat(taskId)
        lifecycleScope.launch {
            block()
            finish()
        }
    }

    private val repo get() = app.repository

    // ---------------- UI pieces ----------------

    @Composable
    private fun Header() {
        val t = task
        Icon(
            imageVector = if (type == AlertType.ALARM) Icons.Outlined.Alarm else Icons.Outlined.NotificationsActive,
            contentDescription = if (type == AlertType.ALARM) "שעון מעורר" else "תזכורת",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = t?.title ?: fallbackTitle,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        val details = when {
            userAlarmId > 0 -> "הגיע הזמן. השעון נוצר ונשמר בצועדים ביחד."\n            isTest -> "זו התראת בדיקה. כך ייראו תזכורות מהסוג הזה."
            t == null -> ""
            else -> listOfNotNull(
                Format.dueLabel(t).takeIf { it.isNotBlank() },
                t.note.takeIf { it.isNotBlank() },
                if (t.snoozeCount >= 2) "נדחתה כבר ${t.snoozeCount} פעמים" else null,
            ).joinToString("\n")
        }
        if (details.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(details, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }

    @Composable
    private fun BigButton(text: String, filled: Boolean = false, onClick: () -> Unit) {
        val modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
        if (filled) Button(onClick = onClick, modifier = modifier) { Text(text, style = MaterialTheme.typography.titleMedium) }
        else OutlinedButton(onClick = onClick, modifier = modifier) { Text(text, style = MaterialTheme.typography.titleMedium) }
        Spacer(Modifier.height(10.dp))
    }

    @Composable
    private fun ColumnScope.MainButtons(ringing: Boolean, flash: Boolean, onMute: () -> Unit, onStopFlash: () -> Unit) {
        if (!isTest) {
            BigButton("בוצע", filled = true) { answer { repo.setDone(taskId, true) } }
            BigButton("לדחות…") { mode = Mode.SNOOZE }
            val stuck = (task?.snoozeCount ?: 0) >= 2
            BigButton(if (stuck) "אני תקוע עם זה" else "קשה לי להתחיל") { mode = Mode.STUCK }
        }
        if (ringing) {
            TextButton(onClick = onMute, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("השתק צליל") }
        }
        if (flash) {
            TextButton(onClick = onStopFlash, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("הפסק להבהב") }
        }
        TextButton(
            onClick = { answer { } },
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text(if (isTest) "סגירה" else "סגירה, אחליט אחר כך") }
    }

    @Composable
    private fun SnoozeButtons() {
        Text("לדחות ל…", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        BigButton("עוד 10 דקות") { answer { repo.snoozeMinutes(taskId, 10) } }
        BigButton("בעוד שעה") { answer { repo.snoozeMinutes(taskId, 60) } }
        BigButton("הערב") { answer { repo.snoozeEvening(taskId) } }
        BigButton("מחר") { answer { repo.snoozeTomorrow(taskId) } }
        bestHour?.let { h ->
            val target = LocalDate.now().let { d -> if (LocalTime.now().hour < h) d else d.plusDays(1) }.atTime(h, 0)
            BigButton("ל־%02d:00, השעה שבה אתה הכי מבצע".format(h)) { answer { repo.snoozeTo(taskId, target) } }
        }
        BigButton("לבחור שעה…") { mode = Mode.PICK_TIME }
        TextButton(onClick = { mode = Mode.MAIN }, modifier = Modifier.heightIn(min = 48.dp)) { Text("חזרה") }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun PickTime() {
        val now = LocalTime.now()
        val state = rememberTimePickerState(initialHour = (now.hour + 1) % 24, initialMinute = 0, is24Hour = true)
        var tomorrow by remember { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !tomorrow, onClick = { tomorrow = false }, label = { Text("היום") }, modifier = Modifier.heightIn(min = 48.dp))
            FilterChip(selected = tomorrow, onClick = { tomorrow = true }, label = { Text("מחר") }, modifier = Modifier.heightIn(min = 48.dp))
        }
        Spacer(Modifier.height(12.dp))
        TimePicker(state = state)
        val target = LocalDate.now().plusDays(if (tomorrow) 1 else 0).atTime(state.hour, state.minute)
        val past = !target.isAfter(LocalDateTime.now())
        if (past) Text("השעה הזאת כבר עברה", color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { answer { repo.snoozeTo(taskId, target) } },
            enabled = !past,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) { Text("לדחות ל־%02d:%02d".format(state.hour, state.minute)) }
        TextButton(onClick = { mode = Mode.SNOOZE }, modifier = Modifier.heightIn(min = 48.dp)) { Text("חזרה") }
    }

    @Composable
    private fun StuckButtons() {
        Text("מה עוצר אותך?", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(12.dp))
        BigButton("גדול עליי") { mode = Mode.SMALL_STEP }
        BigButton("לא ברור מה לעשות") {
            answer {
                repo.markStuck(taskId, "unclear")
                startActivity(MainActivity.openTask(this@AlarmActivity, taskId))
            }
        }
        BigButton("אין לי זמן עכשיו") {
            lifecycleScope.launch { repo.markStuck(taskId, "no_time") }
            mode = Mode.SNOOZE
        }
        BigButton("זה לא באמת חשוב") { mode = Mode.NOT_IMPORTANT }
        TextButton(onClick = { mode = Mode.MAIN }, modifier = Modifier.heightIn(min = 48.dp)) { Text("חזרה") }
    }

    @Composable
    private fun SmallStep() {
        var step by remember { mutableStateOf("") }
        Text("מה הצעד הכי קטן?", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Text(
            "משהו של חמש דקות. המשימה עצמה תחכה למחר בבוקר.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = step, onValueChange = { step = it },
            label = { Text("למשל: לפתוח את הקובץ") },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = { answer { repo.breakDown(taskId, step) } },
            enabled = step.isNotBlank(),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) { Text("להזכיר לי את הצעד בעוד 10 דקות") }
        TextButton(onClick = { answer { repo.breakDown(taskId, null) } }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("בלי צעד, מחר בבוקר")
        }
        TextButton(onClick = { mode = Mode.STUCK }, modifier = Modifier.heightIn(min = 48.dp)) { Text("חזרה") }
    }

    @Composable
    private fun NotImportant() {
        Text("אז מה לעשות איתה?", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(12.dp))
        BigButton("לוותר עליה (לא רלוונטי)") {
            answer { repo.markStuck(taskId, "not_important"); repo.dismiss(taskId) }
        }
        BigButton("להשאיר ברשימה, בלי שעה") {
            answer { repo.markStuck(taskId, "not_important"); repo.unschedule(taskId) }
        }
        TextButton(onClick = { mode = Mode.STUCK }, modifier = Modifier.heightIn(min = 48.dp)) { Text("חזרה") }
    }

    companion object {
        private const val EXTRA_TYPE = "type"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_STUCK = "stuck"

        fun intent(context: Context, taskId: Long, type: AlertType, title: String): Intent =
            Intent(context, AlarmActivity::class.java)
                .putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
                .putExtra(EXTRA_TYPE, type.name)
                .putExtra(EXTRA_TITLE, title)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)

        /** "אני תקוע" from inside the app, without ringing. */
        fun stuck(context: Context, task: Task): Intent =
            intent(context, task.id, AlertType.FULL_SCREEN, task.title).putExtra(EXTRA_STUCK, true)
    }
}
