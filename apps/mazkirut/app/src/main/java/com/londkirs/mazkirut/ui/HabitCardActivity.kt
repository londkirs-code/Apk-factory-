package com.londkirs.mazkirut.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import com.londkirs.mazkirut.alarm.HabitScheduler
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.receiver.HabitReceiver
import com.londkirs.mazkirut.ui.theme.MazkirutTheme
import com.londkirs.mazkirut.util.HabitLogic
import com.londkirs.mazkirut.withHebrew
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * "כרטיס הרגל קופץ": a small card over whatever is on the screen (also the lock screen),
 * with the habit, its streak and why it matters. The tune is played by [HabitReceiver].
 */
class HabitCardActivity : ComponentActivity() {
    private var habit by mutableStateOf<Habit?>(null)
    private var streak by mutableStateOf(0)
    private var why by mutableStateOf("")
    private var answered by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase.withHebrew())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT < 27) {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        load(intent)
        setContent {
            MazkirutTheme(app.settings.value) {
                val h = habit
                Card(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (h == null) {
                            Text("טוען…")
                            return@Column
                        }
                        val done = answered
                        if (done != null) {
                            Text(done, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                            return@Column
                        }
                        Text(h.emoji.ifBlank { "🌱" }, fontSize = 48.sp)
                        Text(
                            h.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center,
                            modifier = Modifier.semantics { heading() },
                        )
                        Text(
                            when {
                                streak >= 2 -> "$streak ימים ברצף. עוד יום אחד?"
                                streak == 1 -> "אתמול עשית. גם היום?"
                                else -> "רגע קטן בשבילך."
                            },
                            style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                        )
                        if (why.isNotBlank()) {
                            Text(
                                "כי $why", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(onClick = { answer(HabitLogic.DONE) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("עשיתי") }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { later() }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("עוד 10 דק'") }
                            OutlinedButton(onClick = { answer(HabitLogic.SKIP) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("לא היום") }
                        }
                        TextButton(onClick = { finish() }, modifier = Modifier.heightIn(min = 48.dp)) { Text("סגירה") }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        load(intent)
    }

    private fun habitId() = intent.getLongExtra(HabitReceiver.EXTRA_HABIT, 0L)

    private fun load(i: Intent) {
        val id = i.getLongExtra(HabitReceiver.EXTRA_HABIT, 0L)
        answered = null
        lifecycleScope.launch {
            val goals = app.goals
            val h = goals.getHabit(id) ?: run { finish(); return@launch }
            val logs = goals.recentLogs().first().filter { it.habitId == id }.associate { it.day to it.status }
            streak = HabitLogic.streak(h, logs, LocalDate.now())
            why = h.trackId?.let { t -> goals.tracks.first().firstOrNull { it.id == t }?.why }.orEmpty().trim()
            habit = h
        }
    }

    private fun clearNotification() =
        NotificationManagerCompat.from(this).cancel(HabitReceiver.notificationId(habitId()))

    private fun answer(status: String) {
        val id = habitId()
        clearNotification()
        lifecycleScope.launch {
            app.goals.mark(id, LocalDate.now(), status)
            answered = if (status == HabitLogic.DONE) {
                if (streak >= 1) "יופי! ${streak + 1} ימים ברצף ✓" else "יופי! ✓"
            } else "בסדר. מחר יום חדש."
            kotlinx.coroutines.delay(1200)
            finish()
        }
    }

    private fun later() {
        clearNotification()
        HabitScheduler(this).later(habitId(), 10)
        finish()
    }

    companion object {
        fun intent(context: Context, habitId: Long): Intent =
            Intent(context, HabitCardActivity::class.java)
                .putExtra(HabitReceiver.EXTRA_HABIT, habitId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
