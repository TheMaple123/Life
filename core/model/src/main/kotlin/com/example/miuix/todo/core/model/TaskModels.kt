package com.example.miuix.todo.core.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID

enum class TaskMode { NORMAL, LATER, RECORD }
enum class TaskStatus { ACTIVE, COMPLETED, ARCHIVED }
enum class TaskPriority { NONE, LOW, MEDIUM, HIGH }
enum class AppThemeMode { SYSTEM, LIGHT, DARK }

const val INBOX_LIST_ID = "inbox"

data class AppSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
)

data class TaskList(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val color: Long = 0xFF3482FF,
)

data class Tag(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
)

data class Task(
    val id: String = UUID.randomUUID().toString(),
    val listId: String,
    val parentId: String? = null,
    val title: String,
    val note: String = "",
    val status: TaskStatus = TaskStatus.ACTIVE,
    val priority: TaskPriority = TaskPriority.NONE,
    val dueDate: LocalDate? = null,
    val dueTime: LocalDateTime? = null,
    val repeatRule: String? = null,
    val tagIds: Set<String> = emptySet(),
    val reminderAt: LocalDateTime? = null,
    val createdAt: LocalDateTime = LocalDateTime.now(),
    val updatedAt: LocalDateTime = createdAt,
    val mode: TaskMode = TaskMode.NORMAL,
    val availableDate: LocalDate? = null,
    val showCountdown: Boolean = false,
) {
    val isRecord: Boolean get() = mode == TaskMode.RECORD
    fun isDeferred(today: LocalDate): Boolean = mode == TaskMode.LATER && (availableDate == null || availableDate.isAfter(today))
}

data class CalendarEvent(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val date: LocalDate,
    val allDay: Boolean = true,
    val color: Long = 0xFF3482FF,
)

enum class HabitFrequency { DAYS, WEEKLY, INTERVAL }

data class Habit(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val weekdays: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
    val active: Boolean = true,
    val createdAt: LocalDate = LocalDate.now(),
    val frequency: HabitFrequency = HabitFrequency.DAYS,
    val weeklyTarget: Int = 3,
    val intervalDays: Int = 2,
    val dailyGoal: Int = 1,
    val startDate: LocalDate = createdAt,
    val durationDays: Int? = null,
    val reminderTimes: Set<LocalTime> = emptySet(),
)

data class HabitLog(
    val habitId: String,
    val date: LocalDate,
    val completed: Boolean,
    val count: Int = if (completed) 1 else 0,
)

data class HabitNote(
    val id: String = UUID.randomUUID().toString(),
    val habitId: String,
    val date: LocalDate,
    val text: String,
)

data class StatsReport(
    val completedToday: Int,
    val totalToday: Int,
    val overdue: Int,
    val completionRate: Float,
    val dailyCompleted: List<Pair<LocalDate, Int>>,
)

data class TaskQuery(
    val listId: String? = null,
    val parentId: String? = null,
    val tagId: String? = null,
    val date: LocalDate? = null,
    val includeCompleted: Boolean = false,
    val includeArchived: Boolean = false,
    val status: TaskStatus? = null,
    val search: String = "",
)

data class TaskStats(
    val total: Int = 0,
    val completed: Int = 0,
    val overdue: Int = 0,
) {
    val completionRatio: Float get() = if (total == 0) 0f else completed.toFloat() / total
}
