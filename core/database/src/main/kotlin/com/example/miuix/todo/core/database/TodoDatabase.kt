package com.example.miuix.todo.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.miuix.todo.core.model.INBOX_LIST_ID

@Database(
    entities = [TaskEntity::class, TaskListEntity::class, CalendarEventEntity::class, TagEntity::class, HabitEntity::class, HabitLogEntity::class, HabitNoteEntity::class],
    version = 7,
    exportSchema = true,
)
abstract class TodoDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tags` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, PRIMARY KEY(`id`))"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS `habits` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `weekdays` TEXT NOT NULL, `active` INTEGER NOT NULL, `createdEpochDay` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                database.execSQL("CREATE TABLE IF NOT EXISTS `habit_logs` (`habitId` TEXT NOT NULL, `epochDay` INTEGER NOT NULL, `completed` INTEGER NOT NULL, PRIMARY KEY(`habitId`, `epochDay`))")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "INSERT OR IGNORE INTO task_lists (id, name, color) VALUES (?, ?, ?)",
                    arrayOf<Any>(INBOX_LIST_ID, "收集箱", 0xFF3482FFL),
                )
                database.execSQL(
                    "UPDATE task_lists SET name = ? WHERE id = ? AND name = ?",
                    arrayOf("收集箱", INBOX_LIST_ID, "收件箱"),
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE habits ADD COLUMN frequency TEXT NOT NULL DEFAULT 'DAYS'")
                database.execSQL("ALTER TABLE habits ADD COLUMN weeklyTarget INTEGER NOT NULL DEFAULT 3")
                database.execSQL("ALTER TABLE habits ADD COLUMN intervalDays INTEGER NOT NULL DEFAULT 2")
                database.execSQL("ALTER TABLE habits ADD COLUMN dailyGoal INTEGER NOT NULL DEFAULT 1")
                database.execSQL("ALTER TABLE habits ADD COLUMN startEpochDay INTEGER")
                database.execSQL("ALTER TABLE habits ADD COLUMN durationDays INTEGER")
                database.execSQL("ALTER TABLE habits ADD COLUMN reminderTimes TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE habit_logs ADD COLUMN count INTEGER NOT NULL DEFAULT 1")
                database.execSQL("UPDATE habit_logs SET count = 0 WHERE completed = 0")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE `habit_notes` (`id` TEXT NOT NULL, `habitId` TEXT NOT NULL, `epochDay` INTEGER NOT NULL, `text` TEXT NOT NULL, PRIMARY KEY(`id`))",
                )
                database.execSQL("CREATE INDEX `index_habit_notes_habitId_epochDay` ON `habit_notes` (`habitId`, `epochDay`)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN mode TEXT NOT NULL DEFAULT 'NORMAL'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN availableEpochDay INTEGER")
                db.execSQL("ALTER TABLE tasks ADD COLUMN showCountdown INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun create(context: Context): TodoDatabase = Room.databaseBuilder(
            context.applicationContext,
            TodoDatabase::class.java,
            "miuix-todo.db",
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
            .addCallback(object : Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.seedDefaults()
                }
            })
            .build()
    }
}
