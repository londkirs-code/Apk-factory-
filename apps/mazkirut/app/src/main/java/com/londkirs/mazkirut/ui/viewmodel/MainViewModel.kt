package com.londkirs.mazkirut.ui.viewmodel

import com.londkirs.mazkirut.alarm.Need
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.alarm.Permissions
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.AppSettings
import com.londkirs.mazkirut.data.model.ListKind
import com.londkirs.mazkirut.data.model.ShoppingHistory
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.util.QuickParse
import com.londkirs.mazkirut.data.model.TaskList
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
    private val repo = application.app.repository
    private val settingsStore = application.app.settings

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

    fun save(task: Task) = viewModelScope.launch {
        val saved = repo.save(task)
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

    fun updateSettings(transform: (AppSettings) -> AppSettings) = settingsStore.update(transform)

    fun rescheduleAll() = viewModelScope.launch { repo.rescheduleAll() }

    /** Shows a sample notification of the chosen type right away. Returns false if notifications are blocked. */
    fun sendTestNotification(type: AlertType): Boolean {
        val context = getApplication<Application>()
        if (!Permissions.notificationsAllowed(context)) {
            askFor(listOf(Need.NOTIFICATIONS))
            return false
        }
        Notifications.show(context, Task(id = -1, title = "התראת בדיקה", alertType = type.name), isTest = true)
        if (type == AlertType.FULL_SCREEN || type == AlertType.ALARM) askFor(Permissions.missingFor(context, type).filter { it == Need.FULL_SCREEN })
        return true
    }
}
