package com.londkirs.mazkirut.ui.screens

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.londkirs.mazkirut.alarm.Ritual
import com.londkirs.mazkirut.data.model.Tool
import com.londkirs.mazkirut.util.Encourage
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.londkirs.mazkirut.data.model.BlockKind
import com.londkirs.mazkirut.data.model.DayBlock
import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.HabitLog
import com.londkirs.mazkirut.data.model.Priority
import com.londkirs.mazkirut.data.model.HomeTile
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList
import com.londkirs.mazkirut.ui.components.ChecklistRow
import com.londkirs.mazkirut.ui.components.TaskCard
import com.londkirs.mazkirut.util.DayClock
import com.londkirs.mazkirut.util.DayPlan
import com.londkirs.mazkirut.util.Format
import com.londkirs.mazkirut.util.HabitLogic
import com.londkirs.mazkirut.util.RepeatRule
import com.londkirs.mazkirut.util.TaskTime
import com.londkirs.mazkirut.util.Zmanim
import com.londkirs.mazkirut.data.local.DailyEntry
import com.londkirs.mazkirut.util.HebrewCalendar
import java.time.LocalDate
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

/** Sort: by date, then time (untimed last), then higher priority first. */
val taskOrder: Comparator<Task> = compareBy<Task>({ it.dueDate ?: Long.MAX_VALUE }, { it.dueTime ?: Int.MAX_VALUE })
    .thenByDescending { it.priority }
    .thenBy { it.createdAt }

class TaskRowCallbacks(
    val onToggleDone: (Task, Boolean) -> Unit,
    val onOpen: (Task) -> Unit,
    val onActions: (Task) -> Unit,
    /** Saves the number picked for a one-tap call/message. */
    val onSaveTarget: (Task, String) -> Unit = { _, _ -> },
)

fun LazyListScope.taskItems(
    tasks: List<Task>,
    lists: Map<Long, TaskList>,
    now: LocalDateTime,
    callbacks: TaskRowCallbacks,
    showListName: Boolean = true,
) {
    items(tasks, key = { it.id }) { task ->
        TaskCard(
            task = task,
            listName = if (showListName) task.listId?.let { lists[it]?.name } else null,
            now = now,
            onToggleDone = { callbacks.onToggleDone(task, it) },
            onOpen = { callbacks.onOpen(task) },
            onActions = { callbacks.onActions(task) },
            onSaveTarget = callbacks.onSaveTarget,
            modifier = Modifier.padding(vertical = 4.dp),
        )
    }
}

/** What the home screen needs beyond the tasks. */
class HomeExtras(
    val hebrewDates: Boolean,
    val place: com.londkirs.mazkirut.util.Place,
    val habits: List<Habit>,
    val habitLogs: List<HabitLog>,
    val blocks: List<DayBlock>,
    val onOpenHabits: () -> Unit,
    val onOpenSchedule: () -> Unit,
    val onAdd: () -> Unit,
    val onFollowUp: (Task, FollowUpAnswer) -> Unit,
    val onRitual: (com.londkirs.mazkirut.alarm.Ritual) -> Unit = {},
    val projects: List<com.londkirs.mazkirut.data.model.Project> = emptyList(),
    val onOpenProjects: () -> Unit = {},
    val abroad: Boolean = false,
    val meatUntil: Long = 0L,
    val onCancelMeat: () -> Unit = {},
    val settings: com.londkirs.mazkirut.data.model.AppSettings = com.londkirs.mazkirut.data.model.AppSettings(),
    val onStartFrame: (String, Long, Long) -> Unit = { _, _, _ -> },
    val onEndFrame: () -> Unit = {},
    val onRemindBefore: (Task, Long) -> Unit = { _, _ -> },
    val allTasks: List<Task> = emptyList(),
    /** "מרכז": a tile for every other part of the app, with what is waiting there. */
    val hub: List<HubTile> = emptyList(),
)

/** One tile of the home hub. [badge] = something waiting (shown in the accent colour). [progress] = a thin bar. */
class HubTile(
    val key: HomeTile,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val value: String,
    val onClick: () -> Unit,
    val badge: Boolean = false,
    val progress: Float? = null,
)

/** A small home tile: icon and name on one line, what waits there on the next. */
@Composable
private fun CompactTile(t: HubTile, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = t.onClick,
        modifier = modifier.heightIn(min = 64.dp).semantics { contentDescription = "${t.title}: ${t.value}" },
        colors = CardDefaults.cardColors(containerColor = if (t.badge) colors.secondaryContainer else colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, if (t.badge) colors.secondary else colors.outlineVariant),
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(t.icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(4.dp))
                Text(t.title, style = MaterialTheme.typography.labelMedium, color = colors.primary, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            Text(t.value, style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            t.progress?.let {
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { it }, modifier = Modifier.fillMaxWidth().height(3.dp),
                    color = colors.primary, trackColor = colors.surfaceVariant,
                )
            }
        }
    }
}

enum class FollowUpAnswer { DONE, NOT_YET, IRRELEVANT }

@Composable
fun TodayScreen(
    tasks: List<Task>,
    lists: Map<Long, TaskList>,
    now: LocalDateTime,
    callbacks: TaskRowCallbacks,
    contentPadding: PaddingValues,
    dayEndsHour: Int = 0,
    dailyEntries: List<DailyEntry>,
    setDailyDone: (Long, Boolean) -> Unit,
    archiveDay: (Long) -> Unit,
    todayArchived: Boolean,
    extras: HomeExtras,
) {
    // After midnight, until the chosen hour, it is still "today".
    val today = DayClock.logicalToday(now, dayEndsHour)
    val todayDay = today.toEpochDay()
    val nowMs = now.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val open = tasks.filter { !it.done && it.quantity.isEmpty() }
    val overdue = open.filter { TaskTime.isOverdue(it, now) }.sortedWith(taskOrder)
    val dueToday = open.filter { it.dueDate == todayDay && !TaskTime.isOverdue(it, now) }.sortedWith(taskOrder)
    val nextUp = dueToday.firstOrNull { it.dueTime != null } ?: overdue.firstOrNull()
    val important = dueToday.filter { it != nextUp && it.priority >= Priority.IMPORTANT }
    val later = dueToday.filter { it != nextUp && it.priority < Priority.IMPORTANT }
    val doneToday = tasks.filter { t ->
        t.done && t.doneAt != null && Instant.ofEpochMilli(t.doneAt).atZone(ZoneId.systemDefault()).toLocalDate() == today
    }.sortedByDescending { it.doneAt }
    var hiddenFollowUps by remember { mutableStateOf(setOf<Long>()) }
    val followUps = open.filter {
        it.remindAt != null && it.remindAt < nowMs - 15 * 60_000L && it.dueDate != null && it.dueDate >= todayDay - 1 && it.id !in hiddenFollowUps
    }.take(3)
    var showDone by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "header") { Header(now, today, extras, nextUp, callbacks) }

        if (followUps.isNotEmpty()) {
            items(followUps, key = { "f-${it.id}" }) { t ->
                FollowUpCard(t) { answer ->
                    if (answer == FollowUpAnswer.NOT_YET) hiddenFollowUps = hiddenFollowUps + t.id
                    extras.onFollowUp(t, answer)
                }
            }
        }

        item(key = "tiles") {
            val totalToday = dueToday.size + overdue.size + doneToday.size
            val todaysHabits = extras.habits.filter { HabitLogic.isScheduled(it, today) }
            val habitsDone = todaysHabits.count { h -> extras.habitLogs.any { it.habitId == h.id && it.day == todayDay && it.status == HabitLogic.DONE } }
            val minute = now.hour * 60 + now.minute
            val todayBlocks = DayPlan.blocksOn(extras.blocks, RepeatRule.bit(today.dayOfWeek))
            val currentBlock = todayBlocks.firstOrNull { minute in it.startMinute until it.endMinute }
            val s = extras.settings
            val own = buildList {
                add(HubTile(HomeTile.PROGRESS, Icons.Outlined.TaskAlt, "היום",
                    when { totalToday == 0 -> "יום פנוי"; doneToday.size == totalToday -> "הכל בוצע ✓"; else -> "${doneToday.size} מתוך $totalToday" },
                    onClick = {}, badge = false, progress = if (totalToday == 0) null else doneToday.size.toFloat() / totalToday))
                if (s.has(com.londkirs.mazkirut.data.model.Tool.HABITS)) add(HubTile(HomeTile.HABITS, Icons.Outlined.Spa, "הרגלים",
                    if (todaysHabits.isEmpty()) "להתחיל" else "$habitsDone מתוך ${todaysHabits.size}", extras.onOpenHabits))
                if (s.has(com.londkirs.mazkirut.data.model.Tool.SCHEDULE)) add(HubTile(HomeTile.SCHEDULE, Icons.Outlined.Schedule, "סדר יום",
                    when {
                        todayBlocks.isEmpty() -> "לתכנן"
                        currentBlock != null -> "${BlockKind.from(currentBlock.kind).emoji} ${currentBlock.title}"
                        else -> "זמן פנוי"
                    }, extras.onOpenSchedule))
                add(HubTile(HomeTile.ADD, Icons.Outlined.Add, "משימה חדשה", "לכתוב למטה", extras.onAdd))
            }
            val shown = (own + extras.hub).filter { it.key.name in s.homeTiles }
            // Small tiles, three in a row, so the whole home fits on one screen.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shown.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { t -> CompactTile(t, Modifier.weight(1f)) }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        if (overdue.isEmpty() && dueToday.isEmpty() && doneToday.isEmpty()) {
            item(key = "empty") {
                Text(
                    "אין משימות כלליות להיום.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )
            }
        }
        val overdueRest = overdue.filter { it != nextUp }
        if (overdueRest.isNotEmpty()) item(key = "overdue") { ListCard("באיחור", overdueRest, now, callbacks) }
        if (important.isNotEmpty()) item(key = "important") { ListCard("החשובות להיום", important, now, callbacks) }
        if (later.isNotEmpty()) item(key = "later") { ListCard("בהמשך היום", later, now, callbacks) }
        val nextSteps = extras.projects.filter { it.status == "ACTIVE" }.mapNotNull { p ->
            tasks.filter { it.projectId == p.id && !it.done }.minByOrNull { it.stepOrder ?: 0 }
        }
        if (nextSteps.isNotEmpty()) {
            item(key = "steps") {
                ListCard("הצעד הבא בפרויקטים", nextSteps, now, callbacks) {
                    TextButton(onClick = extras.onOpenProjects, modifier = Modifier.heightIn(min = 48.dp)) { Text("כל הפרויקטים") }
                }
            }
        }
        if (doneToday.isNotEmpty()) {
            item(key = "done") {
                ListCard("בוצעו היום · ${doneToday.size}", if (showDone) doneToday else emptyList(), now, callbacks) {
                    IconButton(onClick = { showDone = !showDone }) {
                        Icon(if (showDone) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (showDone) "הסתרת מה שבוצע" else "הצגת מה שבוצע")
                    }
                }
            }
        }
        if (extras.settings.showDailyOnHome) {
            val groups = dailyEntries.groupBy { it.day }
            val cutoff = nowMs - java.time.Duration.ofDays(7).toMillis()
            val active = groups.filterValues { entries -> entries.minOf { it.createdAt } > cutoff }
            if (!todayArchived) item(key = "daily-today") {
                DailyChecklist(todayDay, groups[todayDay].orEmpty(), true, setDailyDone, archiveDay)
            }
            for ((day, entries) in active.filterKeys { it != todayDay }) {
                item(key = "daily-$day") { DailyChecklist(day, entries, false, setDailyDone, archiveDay) }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Header(now: LocalDateTime, today: LocalDate, extras: HomeExtras, nextUp: Task?, callbacks: TaskRowCallbacks) {
    val colors = MaterialTheme.colorScheme
    val settings = extras.settings
    val zone = ZoneId.systemDefault()
    val nowMs = System.currentTimeMillis()
    val hasFrame = settings.frameEnd > nowMs
    val quiet = settings.has(Tool.QUIET) && !hasFrame
    val times = settings.has(Tool.ZMANIM)
    val ritual = settings.has(Tool.RITUALS)
    var showFrame by remember { mutableStateOf(false) }
    var showZmanim by remember { mutableStateOf(false) }
    val secondary = colors.onPrimaryContainer.copy(alpha = .79f)
    val compact = MaterialTheme.typography.bodyMedium.copy(lineHeight = 18.sp)

    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        colors = CardDefaults.cardColors(containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = 9.dp, bottom = if (quiet || times || ritual) 0.dp else 10.dp)) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(Format.longDate(today), style = compact, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(end = 8.dp))
                if (extras.hebrewDates) {
                    val day = Zmanim.hebrewDayOf(now, extras.place, zone)
                    val prefix = if (day != now.toLocalDate()) "אור ל" else ""
                    Text(prefix + Format.hebrewDate(day), style = compact, color = secondary)
                }
            }
            if (nextUp == null) {
                FlowRow(Modifier.fillMaxWidth().padding(top = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("אין משימות דחופות", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                    Text("אפשר לפרוק מחשבות או לתכנן צעד קטן", style = compact,
                        modifier = Modifier.padding(top = 3.dp), color = secondary)
                }
            } else {
                val due = Format.dueLabel(nextUp, today)
                val status = if (TaskTime.isOverdue(nextUp, now)) "באיחור" else "הבאה בתור"
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                        Text(listOf(status, due).filter { it.isNotBlank() }.joinToString(" · "),
                            style = compact, color = colors.primary)
                        Text(nextUp.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() })
                    }
                    IconButton(onClick = { callbacks.onActions(nextUp) }) {
                        Icon(Icons.Outlined.MoreVert, "לדחות או לשנות")
                    }
                    Button(onClick = { callbacks.onToggleDone(nextUp, true) },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) { Text("בוצע") }
                }
            }
            if (settings.encouragement) {
                Text(Encourage.ofDay(today), style = compact, color = secondary,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
            }
            if (hasFrame) {
                val end = Instant.ofEpochMilli(settings.frameEnd).atZone(zone).toLocalTime()
                val active = settings.inFrame()
                val label = if (active) "שקט עד" else "שקט מתוכנן עד"
                val title = settings.frameTitle.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("$label ${Format.time(end.hour * 60 + end.minute)}$title", style = compact, modifier = Modifier.weight(1f))
                    TextButton(onClick = extras.onEndFrame) { Text(if (active) "סיים" else "בטל") }
                }
            }
            if (extras.meatUntil > nowMs) {
                val until = Instant.ofEpochMilli(extras.meatUntil).atZone(zone).toLocalTime()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("בשרי עד ${Format.time(until.hour * 60 + until.minute)}", style = compact, modifier = Modifier.weight(1f))
                    TextButton(onClick = extras.onCancelMeat) { Text("ביטול") }
                }
            }
            if (quiet || times || ritual) {
                HorizontalDivider(Modifier.padding(top = 5.dp), color = colors.onPrimaryContainer.copy(alpha = .12f))
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val inset = PaddingValues(horizontal = 5.dp, vertical = 4.dp)
                    if (quiet) TextButton(onClick = { showFrame = true }, contentPadding = inset) {
                        Icon(Icons.Outlined.NotificationsOff, null, Modifier.size(17.dp))
                        Text("שקט", Modifier.padding(start = 5.dp))
                    }
                    if (times) TextButton(onClick = { showZmanim = true }, contentPadding = inset) {
                        val sunset = Zmanim.sunset(today, extras.place, zone)
                        Icon(Icons.Outlined.WbSunny, "זמני היום", Modifier.size(17.dp))
                        Text(sunset?.let { "שקיעה ${Format.time(it.hour * 60 + it.minute)}" } ?: "זמני היום",
                            Modifier.padding(start = 5.dp))
                    }
                    if (ritual) {
                        val evening = now.hour >= 17
                        TextButton(onClick = { extras.onRitual(if (evening) Ritual.EVENING else Ritual.MORNING) },
                            contentPadding = inset) {
                            Icon(Icons.Outlined.TaskAlt, null, Modifier.size(17.dp))
                            Text(if (evening) "סגירת היום" else "לסדר את היום", Modifier.padding(start = 5.dp))
                        }
                    }
                }
            }
        }
    }
    if (showFrame) QuietFrameDialog(
        tasks = extras.allTasks,
        onStart = { title, start, end -> extras.onStartFrame(title, start, end); showFrame = false },
        onRemindBefore = extras.onRemindBefore,
        onDismiss = { showFrame = false },
    )
    if (showZmanim) ZmanimDialog(extras.place, extras.abroad, now) { showZmanim = false }
}

@Composable
private fun FollowUpCard(task: Task, onAnswer: (FollowUpAnswer) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.primary),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("ביצעת כבר?", style = MaterialTheme.typography.labelLarge, color = colors.primary)
            Text(task.title, style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onAnswer(FollowUpAnswer.DONE) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("כן, בוצע") }
                TextButton(onClick = { onAnswer(FollowUpAnswer.NOT_YET) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("עדיין לא") }
                TextButton(onClick = { onAnswer(FollowUpAnswer.IRRELEVANT) }, modifier = Modifier.heightIn(min = 48.dp)) { Text("לא רלוונטי") }
            }
        }
    }
}

@Composable
private fun ProgressTile(done: Int, total: Int, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier.heightIn(min = 120.dp).semantics { contentDescription = "התקדמות היום: $done מתוך $total" },
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { if (total == 0) 0f else done.toFloat() / total },
                    modifier = Modifier.size(56.dp),
                    color = colors.primary, trackColor = colors.surfaceVariant, strokeWidth = 6.dp,
                )
                Text("$done/$total", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                when { total == 0 -> "יום פנוי"; done == total -> "הכל בוצע היום"; else -> "${total - done} נשארו להיום" },
                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Tile(icon: ImageVector, title: String, value: String, detail: String, onClick: () -> Unit, modifier: Modifier, accent: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = modifier.heightIn(min = 120.dp),
        colors = CardDefaults.cardColors(containerColor = if (accent) colors.secondaryContainer else colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, if (accent) colors.secondary else colors.outlineVariant),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = colors.primary)
                Spacer(Modifier.size(6.dp))
                Text(title, style = MaterialTheme.typography.labelLarge, color = colors.primary)
            }
            Text(value, style = MaterialTheme.typography.titleMedium, maxLines = 2)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant, maxLines = 2)
        }
    }
}

@Composable
private fun ListCard(title: String, tasks: List<Task>, now: LocalDateTime, callbacks: TaskRowCallbacks, trailing: (@Composable () -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Column(Modifier.padding(vertical = 6.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = colors.primary, modifier = Modifier.weight(1f).semantics { heading() })
                trailing?.invoke()
            }
            tasks.forEach { t ->
                ChecklistRow(
                    task = t, now = now,
                    onToggleDone = { callbacks.onToggleDone(t, it) },
                    onOpen = { callbacks.onOpen(t) },
                    onActions = { callbacks.onActions(t) },
                    onSaveTarget = callbacks.onSaveTarget,
                )
            }
        }
    }
}

@Composable
private fun DailyChecklist(day: Long, entries: List<DailyEntry>, today: Boolean, onDone: (Long, Boolean) -> Unit, archiveDay: (Long) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var expanded by rememberSaveable(day, today) { mutableStateOf(today) }
    val date = HebrewCalendar.format(HebrewCalendar.fromGregorian(LocalDate.ofEpochDay(day)))
    val order = rememberOrdering("day/$day")
    val tone = com.londkirs.mazkirut.data.local.listTone("day/$day", LocalListColors.current)
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.res.colorResource(tone.background))) {
        Column(Modifier.fillMaxWidth().padding(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { expanded = !expanded }, modifier = Modifier.weight(1f)) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
                        Text("רשימת משימות יומיות", style = MaterialTheme.typography.titleSmall)
                        Text(date, style = MaterialTheme.typography.bodySmall)
                    }
                    Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, if (expanded) "הסתרת המשימות" else "הצגת המשימות")
                }
                IconButton(onClick = { com.londkirs.mazkirut.widget.ListWidget.pin(context, "day/$day") }) {
                    Icon(Icons.Outlined.Widgets, "הוספה כווידג׳ט")
                }
                if (entries.isNotEmpty()) IconButton(onClick = { archiveDay(day) }) {
                    Icon(Icons.Outlined.Archive, "העברה לארכיון")
                }
            }
            if (expanded && entries.isEmpty()) Text("הוסיפו פריט בשדה למטה", Modifier.padding(12.dp))
            if (expanded && entries.isNotEmpty()) {
                androidx.compose.material3.Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
                    Column {
                        for (entry in order.value.daily(entries)) DailyTaskRow(entry.title, entry.done, androidx.compose.ui.res.colorResource(tone.accent)) {
                            onDone(entry.id, it)
                        }
                    }
                }
            }
        }
    }
}
