package com.londkirs.mazkirut.ui

import com.londkirs.mazkirut.withHebrew
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.alarm.ReminderScheduler
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.receiver.ActionReceiver
import com.londkirs.mazkirut.ui.theme.MazkirutTheme
import com.londkirs.mazkirut.util.Format
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

/** Full-screen reminder, shown over the lock screen for "מסך מלא" and "שעון מעורר". */
class AlarmActivity : ComponentActivity() {
    private var task by mutableStateOf<Task?>(null)
    private var taskId = -1L
    private var fallbackTitle by mutableStateOf("")
    private var type by mutableStateOf(AlertType.FULL_SCREEN)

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
            MazkirutTheme(settings.themeMode) {
                AlarmScreen(
                    title = task?.title ?: fallbackTitle,
                    details = task?.let { t ->
                        listOfNotNull(Format.dueLabel(t).takeIf { it.isNotBlank() }, t.note.takeIf { it.isNotBlank() })
                            .joinToString("\n")
                    } ?: if (taskId < 0) "זו התראת בדיקה. כך ייראו תזכורות מהסוג הזה." else "",
                    type = type,
                    isTest = taskId < 0,
                    onDone = { act(ActionReceiver.ACTION_DONE) },
                    onSnooze = { act(ActionReceiver.ACTION_SNOOZE_10) },
                    onClose = { closeOnly() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readIntent(intent)
    }

    private fun readIntent(intent: Intent) {
        taskId = intent.getLongExtra(ReminderScheduler.EXTRA_TASK_ID, -1L)
        fallbackTitle = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        type = AlertType.from(intent.getStringExtra(EXTRA_TYPE))
        task = null
        if (taskId > 0) {
            lifecycleScope.launch { task = app.repository.getTask(taskId) }
        }
    }

    private fun notificationIdNow() = Notifications.notificationId(taskId)

    private fun closeOnly() {
        Notifications.cancel(this, notificationIdNow())
        finish()
    }

    private fun act(action: String) {
        Notifications.cancel(this, notificationIdNow())
        if (taskId < 0) {
            finish(); return
        }
        lifecycleScope.launch {
            ActionReceiver.perform(applicationContext, taskId, action)
            finish()
        }
    }

    companion object {
        private const val EXTRA_TYPE = "type"
        private const val EXTRA_TITLE = "title"

        fun intent(context: Context, taskId: Long, type: AlertType, title: String): Intent =
            Intent(context, AlarmActivity::class.java)
                .putExtra(ReminderScheduler.EXTRA_TASK_ID, taskId)
                .putExtra(EXTRA_TYPE, type.name)
                .putExtra(EXTRA_TITLE, title)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)
    }
}

@Composable
private fun AlarmScreen(
    title: String,
    details: String,
    type: AlertType,
    isTest: Boolean,
    onDone: () -> Unit,
    onSnooze: () -> Unit,
    onClose: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = if (type == AlertType.ALARM) Icons.Outlined.Alarm else Icons.Outlined.NotificationsActive,
                contentDescription = if (type == AlertType.ALARM) "שעון מעורר" else "תזכורת",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(72.dp),
            )
            Spacer(Modifier.height(24.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            if (details.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(40.dp))
            if (!isTest) {
                Button(onClick = onDone, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text("בוצע", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onSnooze, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text("עוד 10 דקות", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(12.dp))
            }
            TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(if (type == AlertType.ALARM) "השתק וסגור" else "סגירה", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
