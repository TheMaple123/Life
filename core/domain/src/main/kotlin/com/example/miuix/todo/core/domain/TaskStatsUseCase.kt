package com.example.miuix.todo.core.domain

import com.example.miuix.todo.core.model.StatsReport
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.TaskStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class TaskStatsUseCase(private val repository: TaskRepository) {
    operator fun invoke(today: LocalDate = LocalDate.now()): Flow<StatsReport> = repository.observeTasks(
        TaskQuery(includeCompleted = true, includeArchived = false)
    ).map { tasks ->
        val daily = (0L..6L).map { offset ->
            val date = today.minusDays(6L - offset)
            date to tasks.count { it.status == TaskStatus.COMPLETED && it.updatedAt.toLocalDate() == date }
        }
        val todayTasks = tasks.filter { it.dueDate == today }
        val completedToday = todayTasks.count { it.status == TaskStatus.COMPLETED }
        val totalToday = todayTasks.size
        val overdue = tasks.count { it.status == TaskStatus.ACTIVE && it.dueDate?.isBefore(today) == true }
        StatsReport(
            completedToday = completedToday,
            totalToday = totalToday,
            overdue = overdue,
            completionRate = if (totalToday == 0) 0f else completedToday.toFloat() / totalToday,
            dailyCompleted = daily,
        )
    }
}
