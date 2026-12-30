package com.londkirs.mazkirut

import com.londkirs.mazkirut.alarm.HabitScheduler
import com.londkirs.mazkirut.alarm.Notifications
import com.londkirs.mazkirut.data.repository.GoalsRepository
import com.londkirs.mazkirut.alarm.ReminderScheduler
import com.londkirs.mazkirut.data.local.AppDatabase
import com.londkirs.mazkirut.data.local.SettingsStore
import com.londkirs.mazkirut.data.repository.TaskRepository
import android.app.Application
import android.content.Context
import com.londkirs.mazkirut.widget.Widgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

class MazkirutApp : Application() {
    val database by lazy { AppDatabase.build(this) }
    val repository by lazy { TaskRepository(database.taskDao(), ReminderScheduler(this)) }
    val settings by lazy { SettingsStore(this) }
    val goals by lazy { GoalsRepository(database.goalsDao(), HabitScheduler(this)) }
    val coach by lazy { com.londkirs.mazkirut.data.repository.CoachRepository(this) }
    val unpack by lazy { com.londkirs.mazkirut.data.repository.UnpackRepository(this) }
    val sync by lazy { com.londkirs.mazkirut.data.sync.SyncManager(this) }
    val share by lazy { com.londkirs.mazkirut.data.sync.ShareManager(this) }

    /** Work that must finish even when the screen that started it closes. */
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        com.londkirs.mazkirut.receiver.FocusCardReceiver.sync(this, settings.value.focusCard)
        repository.onDone = { task -> share.onDone(task) }
        sync.init()
        scope.launch {
            combine(database.taskDao().observeTasks(), database.taskDao().observeLists(), database.dailyDao().observe(), database.listColorsDao().assignments()) { _, _, _, _ -> Unit }
                .debounce(150).collect { com.londkirs.mazkirut.widget.ListWidget.refresh(this@MazkirutApp) }
        }
        // Home-screen widgets follow every change while the app is alive.
        scope.launch {
            combine(database.taskDao().observeTasks(), settings.flow) { t, s -> t to s }
                .debounce(400)
                .collect { (t, s) -> Widgets.refreshAll(this@MazkirutApp, t, s) }
        }
    }
}

val Context.app: MazkirutApp get() = applicationContext as MazkirutApp
