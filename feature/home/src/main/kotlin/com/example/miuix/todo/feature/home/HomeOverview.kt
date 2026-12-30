package com.example.miuix.todo.feature.home

import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskStatus
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

internal data class HomeOverview(
    val completed: Int,
    val activeCount: Int,
    val overdue: Int,
    val dueSoon: Int,
    val upcomingTasks: List<Task>,
    val childrenByParent: Map<String, List<Task>>,
) {
    val total: Int get() = completed + activeCount
}

internal fun List<Task>.toOverview(now: LocalDateTime): HomeOverview {
    val topLevel = filter { it.parentId == null && it.status != TaskStatus.ARCHIVED }
    val active = topLevel.filter { it.status == TaskStatus.ACTIVE }
    val deadlines = active.associateWith { it.effectiveDeadline(now) }
    val soonLimit = now.plusHours(24)
    return HomeOverview(
        completed = topLevel.count { it.status == TaskStatus.COMPLETED },
        activeCount = active.size,
        overdue = deadlines.values.count { it?.isBefore(now) == true },
        dueSoon = deadlines.values.count { deadline ->
            deadline != null && !deadline.isBefore(now) && !deadline.isAfter(soonLimit)
        },
        upcomingTasks = active.sortedWith(
            compareBy<Task> { deadlines[it] == null }.thenBy { deadlines[it] }.thenBy { it.createdAt },
        )
            .take(4)
            .map { task -> task.projectDeadline(deadlines[task]) },
        childrenByParent = filter { it.parentId != null }.groupBy { requireNotNull(it.parentId) },
    )
}

internal fun Task.effectiveDeadline(now: LocalDateTime): LocalDateTime? {
    val initial = dueTime ?: dueDate?.atTime(LocalTime.MAX) ?: return null
    val today = now.toLocalDate()
    if (!initial.toLocalDate().isBefore(today)) return initial
    val date = when (repeatRule) {
        "DAILY" -> today
        "WEEKLY" -> {
            val daysSinceStart = ChronoUnit.DAYS.between(initial.toLocalDate(), today)
            today.plusDays((7L - daysSinceStart % 7L) % 7L)
        }
        else -> return initial
    }
    return date.atTime(initial.toLocalTime())
}

private fun Task.projectDeadline(deadline: LocalDateTime?): Task {
    if (deadline == null) return this
    return copy(dueDate = deadline.toLocalDate(), dueTime = dueTime?.let { deadline })
}
