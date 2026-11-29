package com.londkirs.mazkirut.ui.viewmodel

import com.londkirs.mazkirut.alarm.Need
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.alarm.Permissions
import com.londkirs.mazkirut.app
import com.londkirs.mazkirut.data.model.AlertType
import com.londkirs.mazkirut.data.model.AppSettings
import com.londkirs.mazkirut.data.model.Task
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
import java.time.LocalDateTime

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = application.app.repository
    private val settingsStore = application.app.settings

    val tasks: StateFlow<List<Task>> = repo.tasks.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val lists: StateFlow<List<TaskList>> = repo.lists.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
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

    fun addList(name: String) = viewModelScope.launch { if (name.isNotBlank()) repo.addList(name) }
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
