package com.example.miuix.todo.feature.tasks

import com.example.miuix.todo.core.model.INBOX_LIST_ID
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskMode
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

    @Test
    fun subtasksNeverAppearAsStandaloneTasksInSectionsOrSearch() {
        val now = today.atTime(12, 0)
        val parent = Task(id = "parent", listId = INBOX_LIST_ID, title = "Parent", dueDate = today)
        val child = parent.copy(
            id = "child", parentId = parent.id, title = "Child", note = "child note",
            tagIds = setOf("work"), reminderAt = now.plusMinutes(5),
        )
        val completedChild = child.copy(id = "completedChild", status = TaskStatus.COMPLETED)
        val archivedChild = child.copy(id = "archivedChild", status = TaskStatus.ARCHIVED)
        val completedParent = parent.copy(id = "completedParent", title = "Completed parent", status = TaskStatus.COMPLETED)
        val sections = TaskSections(listOf(parent, child, completedChild, archivedChild, completedParent), today)

        for (view in listOf(TaskView.ALL, TaskView.TODAY, TaskView.NEXT_SEVEN_DAYS, TaskView.INBOX, TaskView.LIST)) {
            assertEquals(view.name, listOf(parent), sections.tasksFor(view, INBOX_LIST_ID))
        }
        assertEquals(emptyList<Task>(), sections.tasksFor(TaskView.TAG, "work"))
        assertEquals(listOf(completedParent), sections.tasksFor(TaskView.COMPLETED))
        assertEquals(emptyList<Task>(), sections.tasksFor(TaskView.ARCHIVED))
        assertEquals(emptyList<Task>(), sections.upcomingReminders(now))
        assertEquals(TaskListGroups(emptyList(), emptyList()), sections.groupsFor(TaskView.ALL, null, "child"))
        assertEquals(
            TaskListGroups(emptyList(), listOf(completedParent)),
            sections.groupsFor(TaskView.ALL, null, "completed parent"),
        )
    }

    @Test
    fun finishedGroupKeepsBothStatusesAndRespectsTheCurrentFilterAndSearch() {
        val active = Task(id = "active", listId = INBOX_LIST_ID, title = "Weekly review", dueDate = today)
        val completed = active.copy(id = "completed", tagIds = setOf("work"), status = TaskStatus.COMPLETED)
        val archived = active.copy(
            id = "archived", listId = "personal", title = "Planning", note = "Review notes",
            status = TaskStatus.ARCHIVED, dueDate = today.plusDays(6),
        )
        val outside = completed.copy(id = "outside", dueDate = today.plusDays(7))
        val sections = TaskSections(listOf(archived, active, completed, outside), today)

        assertEquals(TaskListGroups(listOf(active), listOf(archived, completed, outside)), sections.groupsFor(TaskView.ALL, null, ""))
        assertEquals(listOf(completed), sections.groupsFor(TaskView.TODAY, null, "").finished)
        assertEquals(listOf(archived, completed), sections.groupsFor(TaskView.NEXT_SEVEN_DAYS, null, "").finished)
        assertEquals(listOf(completed, outside), sections.groupsFor(TaskView.INBOX, null, "").finished)
        assertEquals(listOf(completed, outside), sections.groupsFor(TaskView.TAG, "work", "").finished)
        assertEquals(TaskListGroups(emptyList(), listOf(archived)), sections.groupsFor(TaskView.LIST, "personal", "review"))
        assertEquals(TaskListGroups(listOf(archived), emptyList()), sections.groupsFor(TaskView.ARCHIVED, null, ""))
        assertEquals(TaskListGroups(listOf(completed, outside), emptyList()), sections.groupsFor(TaskView.COMPLETED, null, ""))
        assertEquals(TaskListGroups(emptyList(), emptyList()), sections.groupsFor(TaskView.REMINDERS, null, "review"))
    }
    @Test
    fun recordsStayFindableAndDeferredTasksBecomeAvailable() {
        val base = Task(id = "base", listId = INBOX_LIST_ID, title = "base", dueDate = today, tagIds = setOf("tag"))
        val record = base.copy(id = "record", mode = TaskMode.RECORD, status = TaskStatus.COMPLETED)
        val later = base.copy(id = "later", mode = TaskMode.LATER, availableDate = today.plusDays(1))
        val sections = TaskSections(listOf(record, later), today)
        assertEquals(listOf(record), sections.tasksFor(TaskView.RECORD))
        assertEquals(listOf(record), sections.groupsFor(TaskView.LIST, INBOX_LIST_ID, "base").main.filter { it.isRecord })
        assertEquals(listOf(record), sections.groupsFor(TaskView.TAG, "tag", "base").main.filter { it.isRecord })
        assertEquals(emptyList<Task>(), sections.groupsFor(TaskView.ALL, null, "base").finished)
        assertEquals(emptyList<Task>(), sections.tasksFor(TaskView.TODAY))
        assertEquals(listOf(later), sections.tasksFor(TaskView.LATER))
        assertEquals(emptyList<Task>(), TaskSections(listOf(record, later), today.plusDays(1)).tasksFor(TaskView.LATER))
    }
}
