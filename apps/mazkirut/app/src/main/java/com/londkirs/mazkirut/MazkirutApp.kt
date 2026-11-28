package com.londkirs.mazkirut

import android.app.Application
import android.content.Context
import com.londkirs.mazkirut.data.AppDatabase
import com.londkirs.mazkirut.data.Repository
import com.londkirs.mazkirut.data.Settings
import com.londkirs.mazkirut.reminders.Notifications
import com.londkirs.mazkirut.reminders.ReminderScheduler

class MazkirutApp : Application() {
    val database by lazy { AppDatabase.build(this) }
    val repository by lazy { Repository(database.taskDao(), ReminderScheduler(this)) }
    val settings by lazy { Settings(this) }

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
    }
}

val Context.app: MazkirutApp get() = applicationContext as MazkirutApp
