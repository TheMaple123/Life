package com.example.miuix.todo.core.data

import com.example.miuix.todo.core.domain.OccurrenceCalculator
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.model.CalendarEvent
import com.example.miuix.todo.core.model.INBOX_LIST_ID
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

class InMemoryTaskRepository : TaskRepository {
    private val lists = MutableStateFlow(
        listOf(TaskList(id = INBOX_LIST_ID, name = "收集箱"), TaskList(id = "personal", name = "个人"))
    )
    private val tasks = MutableStateFlow(
        listOf(
            Task(id = "welcome", listId = "inbox", title = "整理今天的三件重要事情", priority = com.example.miuix.todo.core.model.TaskPriority.HIGH, dueDate = LocalDate.now()),
            Task(id = "calendar", listId = "personal", title = "查看本周日程", dueDate = LocalDate.now().plusDays(1)),
            Task(id = "design", listId = "personal", title = "确定应用的颜色主题", status = TaskStatus.COMPLETED, dueDate = LocalDate.now()),
        )
    )
    private val events = MutableStateFlow<List<CalendarEvent>>(emptyList())
    private val tags = MutableStateFlow(listOf(Tag(id = "work", name = "工作"), Tag(id = "personal", name = "个人")))

    override fun observeTasks(query: TaskQuery): Flow<List<Task>> {
        // Keep the cross-module nullable property local so Kotlin can safely narrow it.
        val requestedDate = query.date
        return tasks.map { all ->
            all.asSequence()
                .filter { query.listId == null || it.listId == query.listId }
                .filter { query.parentId == null || it.parentId == query.parentId }
                .filter { query.tagId == null || query.tagId in it.tagIds }
                .filter { query.status == null || it.status == query.status }
                .filter { query.status != null || query.includeCompleted || it.status != TaskStatus.COMPLETED }
                .filter { query.status != null || query.includeArchived || it.status != TaskStatus.ARCHIVED }
                .filter { requestedDate == null || OccurrenceCalculator.occursOn(it, requestedDate) }
                .filter { query.search.isBlank() || it.title.contains(query.search, ignoreCase = true) }
                .sortedWith(compareBy<Task> { it.status == TaskStatus.COMPLETED }.thenBy { it.dueDate }.thenBy { it.createdAt })
                .toList()
        }
    }

    override fun observeTask(id: String): Flow<Task?> = tasks.map { all -> all.firstOrNull { it.id == id } }

    override fun observeLists(): Flow<List<TaskList>> = lists
    override fun observeTags(): Flow<List<Tag>> = tags

    override fun observeEvents(month: LocalDate): Flow<List<CalendarEvent>> = events.map { all ->
        all.filter { it.date.year == month.year && it.date.month == month.month }
    }

    override fun observeEvent(id: String): Flow<CalendarEvent?> = events.map { all -> all.firstOrNull { it.id == id } }

    override suspend fun create(task: Task) { tasks.update { it + task } }
    override suspend fun createList(list: TaskList) { lists.update { values -> values.filterNot { it.id == list.id } + list } }
    override suspend fun updateList(list: TaskList) { createList(list) }
    override suspend fun deleteList(id: String) {
        if (id == INBOX_LIST_ID) return
        val replacementId = lists.value.firstOrNull { it.id == INBOX_LIST_ID }?.id
            ?: lists.value.firstOrNull { it.id != id }?.id ?: return
        tasks.update { values -> values.map { if (it.listId == id) it.copy(listId = replacementId) else it } }
        lists.update { values -> values.filterNot { it.id == id } }
    }
    override suspend fun createTag(tag: Tag) { tags.update { values -> values + tag } }
    override suspend fun updateTag(tag: Tag) { tags.update { values -> values.map { if (it.id == tag.id) tag else it } } }
    override suspend fun deleteTag(id: String) {
        tasks.update { values -> values.map { it.copy(tagIds = it.tagIds - id) } }
        tags.update { values -> values.filterNot { it.id == id } }
    }
    override suspend fun createEvent(event: CalendarEvent) { events.update { values -> values.filterNot { it.id == event.id } + event } }
    override suspend fun updateEvent(event: CalendarEvent) { createEvent(event) }
    override suspend fun deleteEvent(id: String) { events.update { values -> values.filterNot { it.id == id } } }

    override suspend fun update(task: Task) { tasks.update { all -> all.map { if (it.id == task.id) task else it } } }

    override suspend fun complete(id: String, completed: Boolean) {
        tasks.update { all -> all.map { if (it.id == id) it.copy(status = if (completed) TaskStatus.COMPLETED else TaskStatus.ACTIVE) else it } }
    }

    override suspend fun archive(id: String) {
        tasks.update { all -> all.map { if (it.id == id) it.copy(status = TaskStatus.ARCHIVED) else it } }
    }

    override suspend fun delete(id: String) {
        tasks.update { all -> all.filterNot { it.id == id || it.parentId == id } }
    }
}
