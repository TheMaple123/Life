package com.example.miuix.todo.core.domain

import com.example.miuix.todo.core.model.StatsReport
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.TaskStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class TaskStatsUseCase(private val repository: TaskRepository) {
    operator fun invoke(
        today: LocalDate = LocalDate.now(),
        now: LocalDateTime = today.atTime(LocalTime.now()),
    ): Flow<StatsReport> = repository.observeTasks(
        TaskQuery(includeCompleted = true, includeArchived = false)
    ).map { allTasks -> calculateTaskStats(allTasks, today, now) }
}

internal fun calculateTaskStats(allTasks: List<Task>, today: LocalDate, now: LocalDateTime): StatsReport {
    val tasks = allTasks.filter { it.parentId == null && !it.isRecord }
    val daily = (0L..6L).map { offset ->
        val date = today.minusDays(6L - offset)
        date to tasks.count { it.status == TaskStatus.COMPLETED && it.updatedAt.toLocalDate() == date }
    }
    val available = tasks.filterNot { it.isDeferred(today) }
    val todayTasks = available.filter { it.effectiveDeadline(now)?.toLocalDate() == today }
    val completedToday = todayTasks.count { it.status == TaskStatus.COMPLETED }
    val totalToday = todayTasks.size
    val overdue = available.count {
        it.status == TaskStatus.ACTIVE && it.effectiveDeadline(now)?.isBefore(now) == true
    }
    return StatsReport(
        completedToday = completedToday,
        totalToday = totalToday,
        overdue = overdue,
        completionRate = if (totalToday == 0) 0f else completedToday.toFloat() / totalToday,
        dailyCompleted = daily,
    )
}
