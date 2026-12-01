package com.example.miuix.todo.core.testing

import com.example.miuix.todo.core.domain.OccurrenceCalculator
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.model.CalendarEvent
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskList
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.TaskStatus
import com.example.miuix.todo.core.model.Tag
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.LocalDate

class FakeTaskRepository(initialTasks: List<Task> = emptyList()) : TaskRepository {
    private val tasks = MutableStateFlow(initialTasks)
    private val lists = MutableStateFlow(listOf(TaskList(id = "inbox", name = "收件箱")))
    private val tags = MutableStateFlow(emptyList<Tag>())
    private val events = MutableStateFlow(emptyList<CalendarEvent>())

    override fun observeTasks(query: TaskQuery): Flow<List<Task>> = tasks.map { values ->
        values.filter { task ->
            (query.listId == null || task.listId == query.listId) &&
                (query.parentId == null || task.parentId == query.parentId) &&
                (query.tagId == null || query.tagId in task.tagIds) &&
                (query.status == null || task.status == query.status) &&
                (query.status != null || query.includeCompleted || task.status != TaskStatus.COMPLETED) &&
                (query.status != null || query.includeArchived || task.status != TaskStatus.ARCHIVED) &&
                (query.date == null || OccurrenceCalculator.occursOn(task, query.date)) &&
                (query.search.isBlank() || task.title.contains(query.search, ignoreCase = true))
        }
    }

    override fun observeTask(id: String): Flow<Task?> = tasks.map { values -> values.firstOrNull { it.id == id } }
    override fun observeLists(): Flow<List<TaskList>> = lists
    override fun observeTags(): Flow<List<Tag>> = tags
    override fun observeEvents(month: LocalDate): Flow<List<CalendarEvent>> = events.map { values -> values.filter { it.date.year == month.year && it.date.month == month.month } }
    override fun observeEvent(id: String): Flow<CalendarEvent?> = events.map { values -> values.firstOrNull { it.id == id } }
    override suspend fun create(task: Task) { tasks.update { it + task } }
    override suspend fun createList(list: TaskList) { lists.update { values -> values.filterNot { it.id == list.id } + list } }
    override suspend fun updateList(list: TaskList) { createList(list) }
    override suspend fun deleteList(id: String) {
        val replacementId = lists.value.firstOrNull { it.id != id }?.id ?: return
        tasks.update { values -> values.map { if (it.listId == id) it.copy(listId = replacementId) else it } }
        lists.update { values -> values.filterNot { it.id == id } }
    }
    override suspend fun createTag(tag: Tag) { tags.update { it + tag } }
    override suspend fun updateTag(tag: Tag) { tags.update { values -> values.map { if (it.id == tag.id) tag else it } } }
    override suspend fun deleteTag(id: String) {
        tasks.update { values -> values.map { it.copy(tagIds = it.tagIds - id) } }
        tags.update { values -> values.filterNot { it.id == id } }
    }
    override suspend fun createEvent(event: CalendarEvent) { events.update { values -> values.filterNot { it.id == event.id } + event } }
    override suspend fun updateEvent(event: CalendarEvent) { createEvent(event) }
    override suspend fun deleteEvent(id: String) { events.update { values -> values.filterNot { it.id == id } } }
    override suspend fun update(task: Task) { tasks.update { values -> values.map { if (it.id == task.id) task else it } } }
    override suspend fun complete(id: String, completed: Boolean) { tasks.update { values -> values.map { if (it.id == id) it.copy(status = if (completed) TaskStatus.COMPLETED else TaskStatus.ACTIVE) else it } } }
    override suspend fun archive(id: String) { tasks.update { values -> values.map { if (it.id == id) it.copy(status = TaskStatus.ARCHIVED) else it } } }
    override suspend fun delete(id: String) { tasks.update { values -> values.filterNot { it.id == id || it.parentId == id } } }
}
