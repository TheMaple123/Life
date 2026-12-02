package com.example.miuix.todo.feature.tasks

import com.example.miuix.todo.core.domain.OccurrenceCalculator
import com.example.miuix.todo.core.model.INBOX_LIST_ID
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskStatus
import java.time.LocalDate
import java.time.LocalDateTime

internal enum class TaskView(val title: String) {
    ALL("所有"), TODAY("今天"), NEXT_SEVEN_DAYS("最近 7 天"), INBOX("收集箱"),
    LIST("清单"), TAG("标签"), COMPLETED("已完成"), ARCHIVED("已放弃"), REMINDERS("任务提醒"),
}

/** All drawer counts and screen results are derived from the same task snapshot. */
internal class TaskSections(tasks: List<Task>, today: LocalDate) {
    private val active = tasks.filter { it.status == TaskStatus.ACTIVE }
    private val completed = tasks.filter { it.status == TaskStatus.COMPLETED }
    private val archived = tasks.filter { it.status == TaskStatus.ARCHIVED }
    private val todayTasks = active.filter { OccurrenceCalculator.occursOn(it, today) }
    private val nextDays = (1L..6).map(today::plusDays)
    private val recent = active.filter { task ->
        OccurrenceCalculator.occursOn(task, today) || nextDays.any { OccurrenceCalculator.occursOn(task, it) }
    }
    private val byList = active.groupBy { it.listId }
    private val byTag = active.flatMap { task -> task.tagIds.map { it to task } }.groupBy({ it.first }, { it.second })
    private val reminders = active.filter { it.reminderAt != null }.sortedBy { it.reminderAt }

    fun tasksFor(view: TaskView, id: String? = null): List<Task> = when (view) {
        TaskView.ALL -> active
        TaskView.TODAY -> todayTasks
        TaskView.NEXT_SEVEN_DAYS -> recent
        TaskView.INBOX -> byList[INBOX_LIST_ID].orEmpty()
        TaskView.LIST -> byList[id].orEmpty()
        TaskView.TAG -> byTag[id].orEmpty()
        TaskView.COMPLETED -> completed
        TaskView.ARCHIVED -> archived
        TaskView.REMINDERS -> reminders
    }

    fun upcomingReminders(now: LocalDateTime): List<Task> =
        reminders.filter { it.reminderAt?.isBefore(now) == false }
}
