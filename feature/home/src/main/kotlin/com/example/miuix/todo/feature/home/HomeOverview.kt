package com.example.miuix.todo.feature.home

import com.example.miuix.todo.core.domain.effectiveDeadline
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskStatus
import java.time.LocalDateTime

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
    val topLevel = filter { it.parentId == null && !it.isRecord && it.status != TaskStatus.ARCHIVED }
    val active = topLevel.filter { it.status == TaskStatus.ACTIVE }
    val available = active.filterNot { it.isDeferred(now.toLocalDate()) }
    val deadlines = available.associateWith { it.effectiveDeadline(now) }
    val soonLimit = now.plusHours(24)
    return HomeOverview(
        completed = topLevel.count { it.status == TaskStatus.COMPLETED },
        activeCount = active.size,
        overdue = deadlines.values.count { it?.isBefore(now) == true },
        dueSoon = deadlines.values.count { deadline ->
            deadline != null && !deadline.isBefore(now) && !deadline.isAfter(soonLimit)
        },
        upcomingTasks = available.sortedWith(
            compareBy<Task> { deadlines[it] == null }.thenBy { deadlines[it] }.thenBy { it.createdAt },
        )
            .take(4)
            .map { task -> task.projectDeadline(deadlines[task]) },
        childrenByParent = filter { it.parentId != null && !it.isRecord }.groupBy { requireNotNull(it.parentId) },
    )
}

private fun Task.projectDeadline(deadline: LocalDateTime?): Task {
    if (deadline == null) return this
    return copy(dueDate = deadline.toLocalDate(), dueTime = dueTime?.let { deadline })
}
