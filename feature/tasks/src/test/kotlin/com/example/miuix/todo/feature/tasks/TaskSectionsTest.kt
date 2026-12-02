package com.example.miuix.todo.feature.tasks

import com.example.miuix.todo.core.model.INBOX_LIST_ID
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskStatus
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskSectionsTest {
    private val today = LocalDate.of(2026, 12, 2)

    @Test
    fun sevenDayFilterIncludesRecurrencesAndStopsBeforeDayEight() {
        val todayTask = Task(listId = INBOX_LIST_ID, title = "Today", dueDate = today)
        val recurring = todayTask.copy(id = "weekly", dueDate = today.minusDays(6), repeatRule = "WEEKLY")
        val lastDay = todayTask.copy(id = "last", dueDate = today.plusDays(6))
        val tooLate = todayTask.copy(id = "outside", dueDate = today.plusDays(7))
        val archived = todayTask.copy(id = "archived", status = TaskStatus.ARCHIVED)
        val sections = TaskSections(listOf(todayTask, recurring, lastDay, tooLate, archived), today)

        assertEquals(listOf(todayTask), sections.tasksFor(TaskView.TODAY))
        assertEquals(listOf(todayTask, recurring, lastDay), sections.tasksFor(TaskView.NEXT_SEVEN_DAYS))
        assertEquals(listOf(archived), sections.tasksFor(TaskView.ARCHIVED))
    }

    @Test
    fun categoryCountsAndUpcomingRemindersExcludeInactiveTasks() {
        val now = today.atTime(12, 0)
        val inboxTask = Task(listId = INBOX_LIST_ID, title = "Inbox", tagIds = setOf("work"), reminderAt = now.minusMinutes(1))
        val listTask = Task(listId = "personal", title = "List", tagIds = setOf("work"), reminderAt = now.plusMinutes(2))
        val completed = listTask.copy(id = "completed", status = TaskStatus.COMPLETED)
        val later = listTask.copy(id = "later", tagIds = emptySet(), reminderAt = now.plusHours(1))
        val sections = TaskSections(listOf(inboxTask, completed, later, listTask), today)

        assertEquals(listOf(inboxTask), sections.tasksFor(TaskView.INBOX))
        assertEquals(listOf(later, listTask), sections.tasksFor(TaskView.LIST, "personal"))
        assertEquals(listOf(inboxTask, listTask), sections.tasksFor(TaskView.TAG, "work"))
        assertEquals(listOf(completed), sections.tasksFor(TaskView.COMPLETED))
        assertEquals(listOf(listTask, later), sections.upcomingReminders(now))
    }
}
