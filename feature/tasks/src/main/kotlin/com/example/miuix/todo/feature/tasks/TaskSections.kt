package com.example.miuix.todo.feature.tasks

import com.example.miuix.todo.core.domain.OccurrenceCalculator
import com.example.miuix.todo.core.model.INBOX_LIST_ID
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskStatus
import java.time.LocalDate
import java.time.LocalDateTime

internal enum class TaskView(val title: String) {
    ALL("所有"), TODAY("今天"), NEXT_SEVEN_DAYS("最近 7 天"), INBOX("收集箱"),
    LIST("清单"), TAG("标签"), COMPLETED("已完成"), ARCHIVED("已放弃"), REMINDERS("任务提醒"), LATER("以后再做"), RECORD("仅记录"),
}

internal data class TaskListGroups(val main: List<Task>, val finished: List<Task>)

/** All drawer counts and screen results are derived from the same task snapshot. */
internal class TaskSections(tasks: List<Task>, private val today: LocalDate) {
    private val records = tasks.filter { it.parentId == null && it.isRecord }
    private val topLevelByStatus = tasks.filter { it.parentId == null && !it.isRecord }.partition { it.status == TaskStatus.ACTIVE }
    private val active = topLevelByStatus.first
    private val finished = topLevelByStatus.second
    private val completed = finished.filter { it.status == TaskStatus.COMPLETED }
    private val archived = finished.filter { it.status == TaskStatus.ARCHIVED }
    private val todayTasks = active.filter { !it.isRecord && !it.isDeferred(today) && OccurrenceCalculator.occursOn(it, today) }
    private val nextDays = (0L..6).map(today::plusDays)
    private val recent = active.filter { !it.isRecord && !it.isDeferred(today) && occursInNextSevenDays(it) }
    private val byList = active.groupBy { it.listId }
    private val byTag = active.flatMap { task -> task.tagIds.map { it to task } }.groupBy({ it.first }, { it.second })
    private val reminders = active.filter { !it.isRecord && it.reminderAt != null }.sortedBy { it.reminderAt }

    fun tasksFor(view: TaskView, id: String? = null): List<Task> = when (view) {
        TaskView.ALL -> active + records
        TaskView.TODAY -> todayTasks
        TaskView.NEXT_SEVEN_DAYS -> recent
        TaskView.INBOX -> byList[INBOX_LIST_ID].orEmpty() + records.filter { it.listId == INBOX_LIST_ID }
        TaskView.LIST -> byList[id].orEmpty() + records.filter { it.listId == id }
        TaskView.TAG -> byTag[id].orEmpty() + records.filter { id != null && id in it.tagIds }
        TaskView.COMPLETED -> completed
        TaskView.ARCHIVED -> archived
        TaskView.REMINDERS -> reminders
        TaskView.LATER -> active.filter { it.isDeferred(today) }
        TaskView.RECORD -> records
    }

    fun upcomingReminders(now: LocalDateTime): List<Task> =
        reminders.filter { it.reminderAt?.isBefore(now) == false }

    fun groupsFor(view: TaskView, id: String?, query: String, upcomingReminders: List<Task> = emptyList()): TaskListGroups {
        val mainTasks = if (view == TaskView.REMINDERS) upcomingReminders else tasksFor(view, id)
        val finishedTasks = when (view) {
            TaskView.ALL -> finished
            TaskView.TODAY -> finished.filter { !it.isRecord && OccurrenceCalculator.occursOn(it, today) }
            TaskView.NEXT_SEVEN_DAYS -> finished.filter { !it.isRecord && occursInNextSevenDays(it) }
            TaskView.INBOX -> finished.filter { it.listId == INBOX_LIST_ID }
            TaskView.LIST -> finished.filter { it.listId == id }
            TaskView.TAG -> if (id == null) emptyList() else finished.filter { id in it.tagIds }
            TaskView.COMPLETED, TaskView.ARCHIVED, TaskView.REMINDERS, TaskView.LATER, TaskView.RECORD -> emptyList()
        }
        return TaskListGroups(mainTasks.matching(query), finishedTasks.matching(query))
    }

    private fun occursInNextSevenDays(task: Task): Boolean =
        nextDays.any { OccurrenceCalculator.occursOn(task, it) }

    private fun List<Task>.matching(query: String): List<Task> =
        if (query.isEmpty()) this else filter {
            it.title.contains(query, ignoreCase = true) || it.note.contains(query, ignoreCase = true)
        }
}
