package com.londkirs.mazkirut.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.londkirs.mazkirut.data.model.DayBlock
import com.londkirs.mazkirut.data.model.DrawerItem
import com.londkirs.mazkirut.data.model.Habit
import com.londkirs.mazkirut.data.model.HabitLog
import com.londkirs.mazkirut.data.model.Project
import com.londkirs.mazkirut.data.model.Series
import com.londkirs.mazkirut.data.model.Track
import com.londkirs.mazkirut.data.model.ShoppingHistory
import com.londkirs.mazkirut.data.model.Task
import com.londkirs.mazkirut.data.model.TaskEvent
import com.londkirs.mazkirut.data.model.TaskList

@Database(entities = [ListColor::class, CategoryName::class, ArchiveFolder::class, ArchivePlace::class, DailyEntry::class, Task::class, TaskList::class, ShoppingHistory::class, Series::class, TaskEvent::class, Habit::class, HabitLog::class, Track::class, DayBlock::class, Project::class, DrawerItem::class, com.londkirs.mazkirut.data.model.Draft::class, com.londkirs.mazkirut.data.model.Miss::class, com.londkirs.mazkirut.data.model.Tombstone::class, com.londkirs.mazkirut.data.model.Person::class, com.londkirs.mazkirut.data.model.Activity::class, com.londkirs.mazkirut.data.model.Handoff::class, com.londkirs.mazkirut.data.model.SharedRef::class], version = 15, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun listColorsDao(): ListColorsDao
    abstract fun archiveDao(): ArchiveDao
    abstract fun dailyDao(): DailyDao
    abstract fun taskDao(): TaskDao
    abstract fun goalsDao(): GoalsDao
    abstract fun drawerDao(): DrawerDao
    abstract fun captureDao(): CaptureDao
    abstract fun syncDao(): SyncDao
    abstract fun socialDao(): SocialDao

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

        /** 0.2.x -> 0.3.0: importance/snooze tracking, repeating reminders and an event log. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `snoozeCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `seriesId` INTEGER")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `dismissed` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `emoji` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `imagePath` TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `series` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, `note` TEXT NOT NULL, `listId` INTEGER, `priority` INTEGER NOT NULL, " +
                        "`alertType` TEXT NOT NULL, `kind` TEXT NOT NULL, `interval` INTEGER NOT NULL, " +
                        "`daysMask` INTEGER NOT NULL, `dayOfMonth` INTEGER NOT NULL, `month` INTEGER NOT NULL, " +
                        "`hebrewMonth` INTEGER NOT NULL, `hebrewDay` INTEGER NOT NULL, `times` TEXT NOT NULL, " +
                        "`startDay` INTEGER NOT NULL, `endDay` INTEGER, `skipShabbat` INTEGER NOT NULL, " +
                        "`pausedUntil` INTEGER, `stopped` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `task_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`taskId` INTEGER NOT NULL, `type` TEXT NOT NULL, `at` INTEGER NOT NULL, `detail` TEXT NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_task_events_taskId` ON `task_events` (`taskId`)")
            }
        }

        /** 0.3.x -> 0.4.0: habits, goal paths and the daily schedule. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, `emoji` TEXT NOT NULL, `frequency` TEXT NOT NULL, `daysMask` INTEGER NOT NULL, " +
                        "`timeMinutes` INTEGER, `windowStart` INTEGER NOT NULL, `windowEnd` INTEGER NOT NULL, " +
                        "`alertType` TEXT NOT NULL, `trackId` INTEGER, `archived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_trackId` ON `habits` (`trackId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habit_logs` (`habitId` INTEGER NOT NULL, `day` INTEGER NOT NULL, " +
                        "`status` TEXT NOT NULL, `at` INTEGER NOT NULL, PRIMARY KEY(`habitId`, `day`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tracks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, `why` TEXT NOT NULL, `archived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `day_blocks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, `kind` TEXT NOT NULL, `startMinute` INTEGER NOT NULL, " +
                        "`endMinute` INTEGER NOT NULL, `daysMask` INTEGER NOT NULL)"
                )
            }
        }

        /** 0.4.x -> 0.5.0: remembered number for one-tap actions. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `actionTarget` TEXT")
            }
        }

        /** 0.5.x -> 0.6.0: projects and their steps. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `projectId` INTEGER")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `stepOrder` INTEGER")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `projects` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, `goal` TEXT NOT NULL, `targetDay` INTEGER, `status` TEXT NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, `doneAt` INTEGER)"
                )
            }
        }

        /** 0.6.x -> 0.7.0: the drawer (people, debts, orders, ideas, info). */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `drawer` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`section` TEXT NOT NULL, `text` TEXT NOT NULL, `person` TEXT NOT NULL, `amount` REAL, " +
                        "`done` INTEGER NOT NULL, `imagePath` TEXT, `createdAt` INTEGER NOT NULL, `doneAt` INTEGER)"
                )
            }
        }

        /** 0.11.x -> 0.12.0: "לפרוק": items waiting for review, and the miss log. */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `drafts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`type` TEXT NOT NULL, `title` TEXT NOT NULL, `details` TEXT NOT NULL, `dueDate` INTEGER, `dueTime` INTEGER, " +
                        "`importance` INTEGER NOT NULL, `confidence` REAL NOT NULL, `question` TEXT, `person` TEXT NOT NULL, `amount` REAL, " +
                        "`drawer` TEXT, `repeatTimes` TEXT NOT NULL, `repeatDays` INTEGER NOT NULL, `repeatUntil` INTEGER, `altType` TEXT, " +
                        "`source` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `misses` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`kind` TEXT NOT NULL, `got` TEXT NOT NULL, `meant` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)"
                )
            }
        }

        /** 0.14.x -> 0.15.0: sync between devices (ids that are the same everywhere, change times, deletions). */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                for (table in listOf("tasks", "lists")) {
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `syncId` TEXT")
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("UPDATE `$table` SET `syncId` = lower(hex(randomblob(16))), `updatedAt` = `createdAt`")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_${table}_syncId` ON `$table` (`syncId`)")
                }
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `sync_tombstones` (`syncId` TEXT NOT NULL, `kind` TEXT NOT NULL, " +
                        "`at` INTEGER NOT NULL, PRIMARY KEY(`syncId`))"
                )
                createSyncTriggers(db, SYNCED_TABLES.take(2))
            }
        }

        /** 0.15.x -> 0.16.0: sync of everything else: repeating reminders, habits and their days, goals, projects, schedule, drawer. */
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                for ((table, _) in SYNCED_TABLES.drop(2)) {
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `syncId` TEXT")
                    db.execSQL("ALTER TABLE `$table` ADD COLUMN `updatedAt` INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("UPDATE `$table` SET `syncId` = lower(hex(randomblob(16))), `updatedAt` = $NOW_MS")
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_${table}_syncId` ON `$table` (`syncId`)")
                }
                createSyncTriggers(db)
            }
        }

        /** 0.15.x -> 0.16.0: "ביחד": people, shared lists, tasks from others, activity. */
        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `fromUid` TEXT")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `fromName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `addedBy` TEXT")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `addedByName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `doneBy` TEXT")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `doneByName` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `lists` ADD COLUMN `shared` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `lists` ADD COLUMN `members` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `lists` ADD COLUMN `owner` TEXT")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `people` (`uid` TEXT NOT NULL, `name` TEXT NOT NULL, `email` TEXT NOT NULL, " +
                        "`status` TEXT NOT NULL, `since` INTEGER NOT NULL, `sentCount` INTEGER NOT NULL, PRIMARY KEY(`uid`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `activity` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `text` TEXT NOT NULL, " +
                        "`at` INTEGER NOT NULL, `peerUid` TEXT)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `handoffs` (`ref` TEXT NOT NULL, `peerUid` TEXT NOT NULL, `peerName` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, `outgoing` INTEGER NOT NULL, `done` INTEGER NOT NULL, `at` INTEGER NOT NULL, " +
                        "`doneAt` INTEGER, PRIMARY KEY(`ref`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `shared_refs` (`syncId` TEXT NOT NULL, `kind` TEXT NOT NULL, `sharedId` TEXT NOT NULL, " +
                        "PRIMARY KEY(`syncId`))"
                )
            }
        }

        /** Table -> cloud collection (also the tombstone kind; tasks and lists keep their 0.14 kinds). */
        val SYNCED_TABLES = listOf(
            "tasks" to "task", "lists" to "list",
            "series" to "series", "habits" to "habits", "tracks" to "tracks",
            "projects" to "projects", "day_blocks" to "blocks", "drawer" to "drawer",
        )

        private const val NOW_MS = "CAST(ROUND((julianday('now') - 2440587.5) * 86400000) AS INTEGER)"

        /**
         * Keeps syncId and updatedAt right without touching every write in the app:
         * a new row gets a syncId; any change that did not set a newer updatedAt itself
         * (that is, every local change) gets "now"; a sync from another device sets its own, newer time.
         * The app's in-memory copies may hold a null syncId: an update never clears it.
         * Deleting a row leaves a tombstone, so the other devices delete it too.
         * Room does not check triggers, so they are created here for new and upgraded databases alike.
         */
        fun createSyncTriggers(db: SupportSQLiteDatabase, tables: List<Pair<String, String>> = SYNCED_TABLES) {
            for ((table, kind) in tables) {
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS `${table}_sync_insert` AFTER INSERT ON `$table` " +
                        "WHEN NEW.syncId IS NULL OR NEW.updatedAt = 0 BEGIN " +
                        "UPDATE `$table` SET syncId = COALESCE(NEW.syncId, lower(hex(randomblob(16)))), " +
                        "updatedAt = CASE WHEN NEW.updatedAt = 0 THEN $NOW_MS ELSE NEW.updatedAt END WHERE id = NEW.id; END"
                )
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS `${table}_sync_update` AFTER UPDATE ON `$table` " +
                        "WHEN NEW.updatedAt <= OLD.updatedAt OR NEW.syncId IS NULL BEGIN " +
                        "UPDATE `$table` SET syncId = COALESCE(NEW.syncId, OLD.syncId, lower(hex(randomblob(16)))), " +
                        "updatedAt = CASE WHEN NEW.updatedAt > OLD.updatedAt THEN NEW.updatedAt ELSE MAX($NOW_MS, OLD.updatedAt + 1) END " +
                        "WHERE id = NEW.id; END"
                )
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS `${table}_sync_delete` AFTER DELETE ON `$table` " +
                        "WHEN OLD.syncId IS NOT NULL BEGIN " +
                        "INSERT OR REPLACE INTO `sync_tombstones` (syncId, kind, at) VALUES (OLD.syncId, '$kind', $NOW_MS); END"
                )
            }
            if (tables.none { it.first == "habits" }) return
            // A habit's day has no row id: in the cloud it is "<habit syncId>:<day>". REPLACE (marking again)
            // does not fire delete triggers, so only a real "unmark" leaves a tombstone.
            db.execSQL(
                "CREATE TRIGGER IF NOT EXISTS `habit_logs_sync_delete` AFTER DELETE ON `habit_logs` " +
                    "WHEN (SELECT syncId FROM habits WHERE id = OLD.habitId) IS NOT NULL BEGIN " +
                    "INSERT OR REPLACE INTO `sync_tombstones` (syncId, kind, at) VALUES " +
                    "((SELECT syncId FROM habits WHERE id = OLD.habitId) || ':' || OLD.day, 'habit_logs', $NOW_MS); END"
            )
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS daily_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, day INTEGER NOT NULL, createdAt INTEGER NOT NULL, title TEXT NOT NULL, done INTEGER NOT NULL)")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS archive_folders (name TEXT NOT NULL PRIMARY KEY)")
                db.execSQL("CREATE TABLE IF NOT EXISTS archive_places (listKey TEXT NOT NULL PRIMARY KEY, folder TEXT NOT NULL)")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS list_colors (listKey TEXT NOT NULL PRIMARY KEY, tone TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS category_names (tone TEXT NOT NULL PRIMARY KEY, label TEXT NOT NULL)")
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE daily_entries ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE daily_entries SET updatedAt = createdAt")
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "mazkirut.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15)
                .addCallback(object : Callback() {
                    // New installs (onCreate) and restored backups from before 0.15 (onOpen): triggers are idempotent.
                    override fun onOpen(db: SupportSQLiteDatabase) = createSyncTriggers(db)
                })
                .build()
    }
}
