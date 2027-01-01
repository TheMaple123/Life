package com.example.miuix.todo.core.domain

import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskMode
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskStatsTest {
    @Test
    fun statisticsUseAvailableTasksAndActualDeadline() {
        val now = LocalDateTime.of(2026, 9, 27, 12, 0)
        val base = Task(
            listId = "inbox", title = "task", dueDate = now.toLocalDate(), dueTime = now.minusMinutes(1),
        )
        val tasks = listOf(
            base,
            base.copy(id = "child", parentId = base.id),
            base.copy(id = "future", dueTime = now.plusMinutes(1)),
            base.copy(id = "record", mode = TaskMode.RECORD),
            base.copy(id = "later", mode = TaskMode.LATER, availableDate = now.toLocalDate().plusDays(1)),
            base.copy(id = "available", mode = TaskMode.LATER, availableDate = now.toLocalDate()),
            base.copy(id = "reminder", dueDate = null, dueTime = null, reminderAt = now.minusMinutes(1)),
        )
        val report = calculateTaskStats(tasks, now.toLocalDate(), now)
        assertEquals(3, report.totalToday)
        assertEquals(2, report.overdue)
    }
}
