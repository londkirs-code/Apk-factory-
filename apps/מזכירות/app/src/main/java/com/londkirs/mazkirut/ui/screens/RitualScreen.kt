package com.londkirs.mazkirut.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.alarm.Ritual
import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.HabitLog
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.HabitLogic
import com.londkirs.mazkirut.util.TaskTime
import com.londkirs.mazkirut.util.WeekStats
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

enum class RitualChoice(val label: String) { KEEP("✓ נשאר"), LESS("↓ פחות דחוף"), TOMORROW("→ למחר"), DROP("לא רלוונטי") }

/** A short, calm check-in: what is on today, and what stays, moves or goes. */
@Composable
fun RitualScreen(
    ritual: Ritual,
    tasks: List<Task>,
    habits: List<Habit>,
    habitLogs: List<HabitLog>,
    now: LocalDateTime,
    onChoice: (Task, RitualChoice) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val today = now.toLocalDate()
    val todayDay = today.toEpochDay()
    val open = tasks.filter { !it.done && it.quantity.isEmpty() && (it.dueDate == null && ritual == Ritual.MORNING || (it.dueDate ?: Long.MAX_VALUE) <= todayDay) }
        .sortedWith(taskOrder)
    val doneToday = tasks.count { t -> t.done && !t.dismissed && t.doneAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() == today } == true }
    val handled = remember { mutableStateOf(mapOf<Long, RitualChoice>()) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val (title, subtitle) = when (ritual) {
                Ritual.MORNING -> "בוקר טוב" to "מה יש היום. לכל משימה: נשארת, פחות דחופה, למחר, או לא רלוונטית."
                Ritual.NOON -> "רגע של צהריים" to "מה נשאר להיום."
                Ritual.EVENING -> "בוא נסגור את היום" to when (doneToday) {
                    0 -> "מה לא נעשה: להעביר למחר?"
                    1 -> "עשית היום דבר אחד. מה לא נעשה: להעביר למחר?"
                    else -> "עשית היום $doneToday דברים. מה לא נעשה: להעביר למחר?"
                }
                Ritual.WEEKLY -> "סיכום השבוע" to "השבוע במספרים"
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
            Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (ritual == Ritual.WEEKLY) {
                val w = WeekStats.of(tasks, habits, habitLogs, today)
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${w.percent}% ממה שתכננת נעשה", style = MaterialTheme.typography.headlineSmall)
                        Text("משימות: ${w.tasksDone} מתוך ${w.tasksPlanned}", style = MaterialTheme.typography.bodyLarge)
                        if (w.habitsPlanned > 0) Text("הרגלים: ${w.habitsDone} מתוך ${w.habitsPlanned}", style = MaterialTheme.typography.bodyLarge)
                        if (w.bestStreak > 1) Text("הרצף הארוך: ${w.bestStreak} ימים", style = MaterialTheme.typography.bodyLarge)
                    }
                }
                if (today.dayOfWeek == DayOfWeek.FRIDAY) Text("שבת שלום!", style = MaterialTheme.typography.titleLarge)
                else Text("שבוע חדש, דף חדש.", style = MaterialTheme.typography.titleMedium)
            } else {
                if (ritual == Ritual.MORNING) {
                    val todays = habits.filter { HabitLogic.isScheduled(it, today) }
                    if (todays.isNotEmpty()) {
                        Text("🌱 הרגלים היום: ${todays.size} · הראשון: ${todays.first().title}", style = MaterialTheme.typography.bodyLarge)
                    }
                    if (open.size <= 2) {
                        Text(
                            "היום רגוע יחסית. יש משהו שתמיד רצית לעשות ולא הגעת אליו? אפשר להתחיל בצעד קטן אחד.",
                            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (open.isEmpty()) {
                    Text(
                        if (ritual == Ritual.EVENING) "אין מה להעביר למחר. יום סגור." else "אין משימות פתוחות. יום פנוי!",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                open.forEach { t ->
                    val choice = handled.value[t.id]
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(t.title, style = MaterialTheme.typography.bodyLarge)
                            val due = Format.dueLabel(t, today)
                            if (due.isNotEmpty()) Text(if (TaskTime.isOverdue(t, now)) "באיחור · $due" else due,
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val options = if (ritual == Ritual.EVENING) listOf(RitualChoice.TOMORROW, RitualChoice.KEEP, RitualChoice.DROP)
                                else RitualChoice.entries
                                options.forEach { c ->
                                    FilterChip(
                                        selected = choice == c,
                                        enabled = choice == null,
                                        onClick = { handled.value = handled.value + (t.id to c); onChoice(t, c) },
                                        label = { Text(c.label) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                if (ritual == Ritual.EVENING && open.any { handled.value[it.id] == null }) {
                    OutlinedButton(onClick = {
                        open.filter { handled.value[it.id] == null }.forEach { t ->
                            handled.value = handled.value + (t.id to RitualChoice.TOMORROW); onChoice(t, RitualChoice.TOMORROW)
                        }
                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("הכל למחר") }
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(onClick = onClose, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("סיימתי") }
        }
    }
}
