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

class MazkirutApp : Application() {
    val database by lazy { AppDatabase.build(this) }
    val repository by lazy { TaskRepository(database.taskDao(), ReminderScheduler(this)) }
    val settings by lazy { SettingsStore(this) }
    val goals by lazy { GoalsRepository(database.goalsDao(), HabitScheduler(this)) }

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
    }
}

val Context.app: MazkirutApp get() = applicationContext as MazkirutApp
