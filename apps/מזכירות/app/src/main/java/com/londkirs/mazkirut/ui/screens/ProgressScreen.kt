package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.HabitLog
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskEvent
import com.londkirs.mazkirut.ui.components.SectionHeader
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.ProgressStats
import com.londkirs.mazkirut.util.WeekStats
import java.time.LocalDate

/** "התקדמות": this week, last week, and how reminders went in the last four weeks. */
@Composable
fun ProgressScreen(tasks: List<Task>, habits: List<Habit>, logs: List<HabitLog>, events: List<TaskEvent>, contentPadding: PaddingValues) {
    val today = LocalDate.now()
    val week = WeekStats.of(tasks, habits, logs, today)
    val lastWeek = WeekStats.of(tasks, habits, logs, today.minusDays(7))
    val r = ProgressStats.of(events)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(contentPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("השבוע: ${week.percent}% ממה שתכננת", style = MaterialTheme.typography.titleLarge)
                Text("משימות ${week.tasksDone} מתוך ${week.tasksPlanned} · הרגלים ${week.habitsDone} מתוך ${week.habitsPlanned}", style = MaterialTheme.typography.bodyLarge)
                Text("שבוע שעבר: ${lastWeek.percent}%", style = MaterialTheme.typography.bodyMedium)
                if (week.bestStreak > 1) Text("רצף ארוך: ${week.bestStreak} ימים", style = MaterialTheme.typography.bodyMedium)
            }
        }
        SectionHeader("תזכורות, ב־4 השבועות האחרונים")
        if (r.reminded == 0) {
            Text("עוד אין נתונים. אחרי כמה תזכורות יופיע כאן מה עובד לך.", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Stat("נענו בזמן", "${r.doneOnTime} מתוך ${r.reminded}")
            Stat("דחיות", "${r.snoozes}")
            Stat("בלי מענה", "${r.noAnswer}")
            r.typicalMinutesToDone?.let { Stat("מהתזכורת עד הביצוע, בדרך כלל", Format.duration(it)) }
            r.snoozeHour?.let { Stat("מתי הכי דוחים", "סביב %02d:00".format(it)) }
            r.doneHour?.let { Text("רוב הדברים נעשים אצלך סביב %02d:00. כדאי לשים שם את מה שחשוב.".format(it), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary) }
            if (r.stuckReasons.isNotEmpty()) {
                SectionHeader("מה עוצר אותך")
                r.stuckReasons.entries.sortedByDescending { it.value }.forEach { (k, v) -> Stat(ProgressStats.reasonLabel(k), "$v פעמים") }
            }
            if (r.mostSnoozed.isNotEmpty()) {
                SectionHeader("נדחו הכי הרבה")
                r.mostSnoozed.forEach { (id, n) ->
                    tasks.firstOrNull { it.id == id }?.let { Stat(it.title, "$n פעמים") }
                }
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}
