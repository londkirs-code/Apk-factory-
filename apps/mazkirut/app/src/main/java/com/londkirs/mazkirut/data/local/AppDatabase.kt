package com.londkirs.mazkirut.data.local

import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Task::class, TaskList::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "mazkirut.db").build()
    }
}
