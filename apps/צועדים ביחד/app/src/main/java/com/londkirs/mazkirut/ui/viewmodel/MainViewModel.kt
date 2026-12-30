package com.londkirs.mazkirut.ui.viewmodel

import com.londkirs.mazkirut.alarm.Need
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.alarm.Permissions
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.AppSettings
import com.londkirs.mazkirut.data.model.ListKind
import com.londkirs.mazkirut.data.model.DayBlock
import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.HabitLog
import com.londkirs.mazkirut.data.model.Track
import com.londkirs.mazkirut.data.repository.PathTemplate
import com.londkirs.mazkirut.util.DayAnswers
import com.londkirs.mazkirut.data.model.Series
import com.londkirs.mazkirut.data.model.ShoppingHistory
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.util.QuickParse
import com.londkirs.mazkirut.util.withRule
import com.londkirs.mazkirut.data.model.TaskList
import androidx.room.withTransaction
import com.londkirs.mazkirut.data.local.DailyEntry
import com.londkirs.mazkirut.util.DayClock
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val database = application.app.database
    private val dailyDao = database.dailyDao()
    val dailyEntries = dailyDao.observe().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun setDailyDone(id: Long, done: Boolean) = viewModelScope.launch { dailyDao.setDone(id, done) }

    suspend fun addDaily(title: String, alsoGeneral: Boolean, selectedDay: Long? = null) {
        val now = LocalDateTime.now()
        val day = selectedDay ?: DayClock.logicalToday(now, settings.value.dayEndsHour).toEpochDay()
        val entry = DailyEntry(day = day, createdAt = System.currentTimeMillis(), title = title.trim())
        val saved = database.withTransaction {
            dailyDao.insert(entry)
            if (alsoGeneral) {
                val parsed = QuickParse.task(title, now)
                repo.save(newTask(false, null).copy(title = parsed.title, dueDate = parsed.dueDate ?: day,
                    dueTime = parsed.dueTime, reminderOn = parsed.dueTime != null))
            } else null
        }
        if (saved?.remindAt != null) askFor(Permissions.missingFor(getApplication(), AlertType.from(saved.alertType)))
    }

    private val repo = application.app.repository
    private val settingsStore = application.app.settings
    private val goals = application.app.goals

    val habits: StateFlow<List<Habit>> = goals.habits.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val tracks: StateFlow<List<Track>> = goals.tracks.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val habitLogs: StateFlow<List<HabitLog>> = goals.recentLogs().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val blocks: StateFlow<List<DayBlock>> = goals.blocks.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // ---- ביחד ----
    private val social = application.app.database.socialDao()
    private val share = application.app.share
    val people = social.observePeople().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val activity = social.observeActivity().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val handoffs = social.observeHandoffs().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val user = com.londkirs.mazkirut.data.sync.Account.observe(application)
        .stateIn(viewModelScope, SharingStarted.Eagerly, com.londkirs.mazkirut.data.sync.Account.current())
    val shareConfigured = com.londkirs.mazkirut.data.sync.Account.configured(application)

    fun invite(email: String, onResult: (com.londkirs.mazkirut.data.sync.ShareManager.InviteResult) -> Unit) =
        viewModelScope.launch { onResult(share.invite(email)) }
    fun acceptPerson(p: com.londkirs.mazkirut.data.model.Person) = viewModelScope.launch { share.accept(p) }
    fun disconnect(p: com.londkirs.mazkirut.data.model.Person) = viewModelScope.launch { share.disconnect(p) }
    fun transfer(t: Task, p: com.londkirs.mazkirut.data.model.Person, onDone: (Boolean) -> Unit) = viewModelScope.launch { onDone(share.transfer(t, p)) }
    fun shareTask(t: Task, p: com.londkirs.mazkirut.data.model.Person, onDone: (Boolean) -> Unit) = viewModelScope.launch { onDone(share.shareTask(t, p)) }
    fun nudge(t: Task, p: com.londkirs.mazkirut.data.model.Person, type: AlertType, onDone: (Boolean) -> Unit) =
        viewModelScope.launch { onDone(share.nudge(t, p, type)) }
    fun shareListWith(list: TaskList, chosen: List<com.londkirs.mazkirut.data.model.Person>, onDone: (Boolean) -> Unit) =
        viewModelScope.launch { onDone(share.shareList(list, chosen)) }

    fun saveHabit(habit: Habit) = viewModelScope.launch {
        goals.saveHabit(habit)
        if (habit.timeMinutes != null || habit.frequency == "RANDOM") askFor(Permissions.missingFor(getApplication(), if (habit.alertType == AlertType.FULL_SCREEN.name) AlertType.FULL_SCREEN else AlertType.NORMAL))
    }
    fun deleteHabit(habit: Habit) = viewModelScope.launch { goals.deleteHabit(habit.id) }
    fun markHabit(habit: Habit, status: String?) = viewModelScope.launch { goals.mark(habit.id, LocalDate.now(), status) }
    fun saveTrack(track: Track, onSaved: (Long) -> Unit = {}) = viewModelScope.launch { onSaved(goals.saveTrack(track)) }
    fun deleteTrack(track: Track) = viewModelScope.launch { goals.deleteTrack(track.id) }
    fun addTemplate(t: PathTemplate) = viewModelScope.launch { goals.addTemplate(t) }

    val projects: StateFlow<List<com.londkirs.mazkirut.data.model.Project>> =
        goals.projects.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val events: StateFlow<List<com.londkirs.mazkirut.data.model.TaskEvent>> =
        repo.recentEvents().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun saveProject(p: com.londkirs.mazkirut.data.model.Project, onSaved: (Long) -> Unit = {}) =
        viewModelScope.launch { onSaved(goals.saveProject(p)) }

    fun addStep(projectId: Long, title: String, order: Int) = viewModelScope.launch {
        if (title.isNotBlank()) repo.save(Task(title = title.trim(), projectId = projectId, stepOrder = order))
    }

    /** Moves a step up or down by swapping orders with its neighbour. */
    fun moveStep(steps: List<Task>, step: Task, delta: Int) = viewModelScope.launch {
        val sorted = steps.sortedBy { it.stepOrder ?: 0 }
        val i = sorted.indexOfFirst { it.id == step.id }
        val j = i + delta
        if (i < 0 || j !in sorted.indices) return@launch
        val a = sorted[i]
        val b = sorted[j]
        repo.save(a.copy(stepOrder = j))
        repo.save(b.copy(stepOrder = i))
    }

    fun deleteProject(p: com.londkirs.mazkirut.data.model.Project) = viewModelScope.launch {
        tasks.value.filter { it.projectId == p.id }.forEach { repo.delete(it.id) }
        goals.deleteProjectRow(p.id)
    }

    /** "אווירת עבודה": the app's reminders stay quiet for [minutes], then asks how it went. */
    fun startFocus(minutes: Int) {
        val until = System.currentTimeMillis() + minutes * 60_000L
        settingsStore.update { it.copy(focusUntil = until) }
        com.londkirs.mazkirut.receiver.FocusReceiver.schedule(getApplication(), until)
    }

    fun stopFocus() {
        settingsStore.update { it.copy(focusUntil = 0L) }
        com.londkirs.mazkirut.receiver.FocusReceiver.cancel(getApplication())
    }

    private val drawerDao = application.app.database.drawerDao()
    val drawer: StateFlow<List<com.londkirs.mazkirut.data.model.DrawerItem>> =
        drawerDao.observe().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Adds a drawer line; returns the section it landed in. */
    fun addDrawer(line: String, fallback: com.londkirs.mazkirut.data.model.DrawerSection): com.londkirs.mazkirut.data.model.DrawerSection? {
        if (line.isBlank()) return null
        val p = com.londkirs.mazkirut.util.DrawerParse.parse(line, fallback)
        viewModelScope.launch {
            drawerDao.insert(com.londkirs.mazkirut.data.model.DrawerItem(section = p.section.name, text = p.text, person = p.person, amount = p.amount))
        }
        return p.section
    }
    fun saveDrawer(item: com.londkirs.mazkirut.data.model.DrawerItem) = viewModelScope.launch {
        if (item.id == 0L) drawerDao.insert(item) else drawerDao.update(item)
    }
    fun toggleDrawer(item: com.londkirs.mazkirut.data.model.DrawerItem) = viewModelScope.launch {
        drawerDao.update(item.copy(done = !item.done, doneAt = if (!item.done) System.currentTimeMillis() else null))
    }
    fun deleteDrawer(item: com.londkirs.mazkirut.data.model.DrawerItem) = viewModelScope.launch {
        com.londkirs.mazkirut.ui.components.TaskImages.delete(item.imagePath)
        drawerDao.delete(item.id)
    }
    fun clearDrawerDone(section: com.londkirs.mazkirut.data.model.DrawerSection) = viewModelScope.launch { drawerDao.clearDone(section.name) }

    fun startFrame(title: String, start: Long, end: Long) =
        com.londkirs.mazkirut.receiver.QuietFrameReceiver.start(getApplication(), title, start, end)
    fun endFrame() = com.londkirs.mazkirut.receiver.QuietFrameReceiver.end(getApplication())
    /** "לא, תזכיר לפני": the reminder moves to 10 minutes before the quiet starts. */
    fun remindBefore(task: Task, startMs: Long) = viewModelScope.launch {
        repo.snoozeTo(task.id, java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(startMs - 10 * 60_000L), java.time.ZoneId.systemDefault()))
    }

    fun cleanDone(onDone: (Int) -> Unit) = viewModelScope.launch {
        onDone(getApplication<Application>().app.database.taskDao().deleteAllDone())
    }

    fun deleteAll() = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
        val app = getApplication<Application>()
        tasks.value.forEach { com.londkirs.mazkirut.alarm.ReminderScheduler(app).cancel(it.id) }
        habits.value.forEach { com.londkirs.mazkirut.alarm.HabitScheduler(app).cancel(it.id) }
        app.app.database.clearAllTables()
        java.io.File(app.filesDir, "images").deleteRecursively()
    }

    fun buildSchedule(a: DayAnswers) = viewModelScope.launch { goals.buildSchedule(a) }
    fun saveBlock(b: DayBlock) = viewModelScope.launch { goals.saveBlock(b) }
    fun deleteBlock(b: DayBlock) = viewModelScope.launch { goals.deleteBlock(b.id) }
    fun clearSchedule() = viewModelScope.launch { goals.clearSchedule() }

    /** "שבץ": gives a task a time today, with a reminder. */
    fun placeAt(task: Task, minute: Int) = save(
        task.copy(dueDate = LocalDate.now().toEpochDay(), dueTime = minute, reminderOn = true)
    )

    val tasks: StateFlow<List<Task>> = repo.tasks.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val lists: StateFlow<List<TaskList>> = repo.lists.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val shoppingHistory: StateFlow<List<ShoppingHistory>> =
        repo.shoppingHistory.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val settings: StateFlow<AppSettings> = settingsStore.flow

    /** Ticks every 30 seconds so "באיחור" and "היום" stay correct while the app is open. */
    val now: StateFlow<LocalDateTime> = flow {
        while (true) {
            emit(LocalDateTime.now())
            delay(30_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocalDateTime.now())

    /** Permissions still missing for the reminder just saved; the UI explains and asks one by one. */
    private val _pendingNeeds = MutableStateFlow<List<Need>>(emptyList())
    val pendingNeeds: StateFlow<List<Need>> = _pendingNeeds.asStateFlow()
    private val declinedThisSession = mutableSetOf<Need>()

    fun newTask(dueToday: Boolean, listId: Long?): Task {
        val s = settings.value
        return Task(
            title = "",
            listId = listId,
            dueDate = if (dueToday) java.time.LocalDate.now().toEpochDay() else null,
            alertType = s.defaultAlertType.name,
            remindBeforeMin = s.defaultRemindBeforeMin,
        )
    }

    fun eventsFor(taskId: Long) = repo.eventsFor(taskId)

    fun save(task: Task) = viewModelScope.launch {
        val saved = repo.save(task, logEdit = true)
        if (saved.remindAt != null) askFor(Permissions.missingFor(getApplication(), AlertType.from(saved.alertType)))
    }

    private fun askFor(needs: List<Need>) {
        val list = needs.filter { it !in declinedThisSession }
        if (list.isNotEmpty()) _pendingNeeds.value = list
    }

    /** Called when the user answered (or skipped) the first pending permission. */
    fun needHandled(need: Need, declined: Boolean) {
        if (declined) declinedThisSession += need
        _pendingNeeds.value = _pendingNeeds.value.filter { it != need }
    }

    fun setDone(task: Task, done: Boolean) = viewModelScope.launch { repo.setDone(task.id, done) }
    fun snooze10(task: Task) = viewModelScope.launch {
        repo.snoozeMinutes(task.id, 10)
        askFor(Permissions.missingFor(getApplication(), AlertType.from(task.alertType)))
    }
    fun snoozeTomorrow(task: Task) = viewModelScope.launch { repo.snoozeTomorrow(task.id) }
    fun delete(task: Task) = viewModelScope.launch { repo.delete(task.id) }

    /**
     * The quick-add line: creates the task right away from one line of text.
     * Regular lists understand "מחר", "17:30" etc.; shopping lists understand amounts ("2 חלב").
     * Returns the title that was added (for the screen-reader announcement), or null if empty.
     */
    fun quickAdd(text: String, listId: Long?, kind: ListKind, dueTodayByDefault: Boolean): String? {
        if (text.isBlank()) return null
        val task = when (kind) {
            ListKind.SHOPPING -> {
                val item = QuickParse.shopping(text)
                Task(title = item.title, quantity = item.quantity, listId = listId)
            }
            ListKind.LIST -> {
                QuickParse.repeat(text, LocalDateTime.now())?.let { r ->
                    val defaults = settings.value
                    saveSeries(
                        Series(
                            title = r.title, listId = listId, alertType = defaults.defaultAlertType.name,
                            kind = r.rule.kind.name, startDay = r.rule.startDay,
                        ).withRule(r.rule)
                    )
                    return r.title
                }
                val parsed = QuickParse.task(text, LocalDateTime.now())
                newTask(dueToday = false, listId = listId).copy(
                    title = parsed.title,
                    dueDate = parsed.dueDate ?: if (dueTodayByDefault) LocalDate.now().toEpochDay() else null,
                    dueTime = parsed.dueTime,
                    reminderOn = parsed.dueTime != null,
                )
            }
        }
        save(task)
        return task.title
    }

    /** One tap on a "קונים בדרך כלל" suggestion. */
    fun addShoppingSuggestion(name: String, listId: Long) = viewModelScope.launch {
        repo.save(Task(title = name, listId = listId))
    }

    fun addList(name: String, kind: ListKind, onCreated: (Long) -> Unit = {}) = viewModelScope.launch {
        if (name.isNotBlank()) onCreated(repo.addList(name, kind))
    }
    fun clearDone(listId: Long?) = viewModelScope.launch { repo.clearDone(listId) }
    fun finishShopping(listId: Long) = viewModelScope.launch { repo.finishShopping(listId) }
    fun renameList(list: TaskList, name: String) = viewModelScope.launch { if (name.isNotBlank()) repo.renameList(list, name) }
    fun deleteList(list: TaskList) = viewModelScope.launch { repo.deleteList(list.id) }

    /** A task to open in the editor (from a notification or "לא ברור מה לעשות"). */
    private val _openTask = MutableStateFlow<Long?>(null)
    val openTask: StateFlow<Long?> = _openTask.asStateFlow()
    fun requestOpenTask(id: Long) { _openTask.value = id }

    private val _ritual = MutableStateFlow<com.londkirs.mazkirut.alarm.Ritual?>(null)
    val ritual: StateFlow<com.londkirs.mazkirut.alarm.Ritual?> = _ritual.asStateFlow()
    fun openRitual(r: com.londkirs.mazkirut.alarm.Ritual) { _ritual.value = r }
    fun closeRitual() { _ritual.value = null }

    /** "פחות דחוף": one step down in importance. */
    fun lessUrgent(task: Task) = save(task.copy(priority = (task.priority - 1).coerceAtLeast(com.londkirs.mazkirut.data.model.Priority.LOW)))

    fun saveActionTarget(task: Task, number: String) = viewModelScope.launch {
        repo.getTask(task.id)?.let { repo.save(it.copy(actionTarget = number)) }
    }

    private fun scheduleRituals() {
        com.londkirs.mazkirut.alarm.RitualScheduler(getApplication()).scheduleAll(settings.value)
        com.londkirs.mazkirut.receiver.ZmanReceiver.schedule(getApplication(), settings.value)
    }

    fun startMeat() = com.londkirs.mazkirut.receiver.MeatReceiver.start(getApplication())
    fun cancelMeat() = com.londkirs.mazkirut.receiver.MeatReceiver.cancel(getApplication())
    fun openTaskHandled() { _openTask.value = null }

    val series: StateFlow<List<Series>> = repo.series.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun dismiss(task: Task) = viewModelScope.launch { repo.dismiss(task.id) }
    fun snoozeHour(task: Task) = viewModelScope.launch { repo.snoozeMinutes(task.id, 60) }
    fun snoozeEvening(task: Task) = viewModelScope.launch { repo.snoozeEvening(task.id) }

    /** Saves a repeating reminder; [replacing] is a one-time task it was converted from. */
    fun saveSeries(series: Series, replacing: Task? = null) = viewModelScope.launch {
        repo.saveSeries(series)
        replacing?.takeIf { it.id != 0L && it.seriesId == null }?.let { repo.delete(it.id) }
        askFor(Permissions.missingFor(getApplication(), AlertType.from(series.alertType).let { if (it == AlertType.AUTO) AlertType.NORMAL else it }))
    }
    fun pauseSeries(series: Series, until: Long) = viewModelScope.launch { repo.pauseSeries(series.id, until) }
    fun resumeSeries(series: Series) = viewModelScope.launch { repo.resumeSeries(series.id) }
    fun stopSeries(series: Series) = viewModelScope.launch { repo.stopSeries(series.id) }
    fun deleteSeries(series: Series) = viewModelScope.launch { repo.deleteSeries(series.id) }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settingsStore.update(transform)
        scheduleRituals()
    }

    fun rescheduleAll() = viewModelScope.launch { repo.rescheduleAll(); goals.rescheduleAll(); scheduleRituals() }

    /** Shows a sample notification of the chosen type right away. Returns false if notifications are blocked. */
    fun sendTestNotification(type: AlertType): Boolean {
        val context = getApplication<Application>()
        if (!Permissions.notificationsAllowed(context)) {
            askFor(listOf(Need.NOTIFICATIONS))
            return false
        }
        Notifications.showReminder(context, Task(id = -1, title = "התראת בדיקה", alertType = type.name), settings.value, isTest = true)
        if (type == AlertType.FULL_SCREEN || type == AlertType.ALARM) askFor(Permissions.missingFor(context, type).filter { it == Need.FULL_SCREEN || it == Need.OVERLAY })
        return true
    }
}
