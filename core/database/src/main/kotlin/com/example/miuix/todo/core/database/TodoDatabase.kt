package com.example.miuix.todo.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [TaskEntity::class, TaskListEntity::class, CalendarEventEntity::class, TagEntity::class, HabitEntity::class, HabitLogEntity::class],
    version = 3,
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

        fun create(context: Context): TodoDatabase = Room.databaseBuilder(
            context.applicationContext,
            TodoDatabase::class.java,
            "miuix-todo.db",
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3)
            .addCallback(object : Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.seedDefaults()
                }
            })
            .build()
    }
}
