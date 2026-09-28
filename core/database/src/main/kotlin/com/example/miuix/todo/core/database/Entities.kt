package com.example.miuix.todo.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "task_lists")
data class TaskListEntity(@PrimaryKey val id: String, val name: String, val color: Long)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val listId: String,
    val parentId: String?,
    val title: String,
    val note: String,
    val status: String,
    val priority: String,
    val dueEpochDay: Long?,
    val dueEpochMillis: Long?,
    val repeatRule: String?,
    val tagIds: String,
    val reminderEpochMillis: Long?,
    val createdEpochMillis: Long,
    val updatedEpochMillis: Long,
)

@Entity(tableName = "calendar_events")
data class CalendarEventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val epochDay: Long,
    val allDay: Boolean,
    val color: Long,
)

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey val id: String,
    val name: String,
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey val id: String,
    val title: String,
    val weekdays: String,
    val active: Boolean,
    val createdEpochDay: Long,
)

@Entity(tableName = "habit_logs", primaryKeys = ["habitId", "epochDay"])
data class HabitLogEntity(
    val habitId: String,
    val epochDay: Long,
    val completed: Boolean,
)
