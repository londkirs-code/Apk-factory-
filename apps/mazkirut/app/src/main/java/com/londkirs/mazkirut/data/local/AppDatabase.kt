package com.londkirs.mazkirut.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.londkirs.mazkirut.data.model.ShoppingHistory
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskList

@Database(entities = [Task::class, TaskList::class, ShoppingHistory::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao

    companion object {
        /** 0.1.x -> 0.2.0: shopping quantities, list kinds and purchase history. Keeps existing tasks. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `quantity` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `lists` ADD COLUMN `kind` TEXT NOT NULL DEFAULT 'LIST'")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `shopping_history` (`name` TEXT NOT NULL, " +
                        "`count` INTEGER NOT NULL, `lastAt` INTEGER NOT NULL, PRIMARY KEY(`name`))"
                )
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "mazkirut.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
