package com.example.miuix.todo.core.data

import com.example.miuix.todo.core.database.TaskDao
import com.example.miuix.todo.core.domain.OccurrenceCalculator
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.model.CalendarEvent
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskList
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.TaskStatus
import com.example.miuix.todo.core.model.Tag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

class RoomTaskRepository(private val dao: TaskDao) : TaskRepository {
    override fun observeTasks(query: TaskQuery): Flow<List<Task>> {
        // Keep the cross-module nullable property local so Kotlin can safely narrow it.
        val requestedDate = query.date
        return dao.observeTasks().map { entities ->
            entities.asSequence().map { it.toModel() }
            .filter { query.listId == null || it.listId == query.listId }
            .filter { query.parentId == null || it.parentId == query.parentId }
            .filter { query.tagId == null || query.tagId in it.tagIds }
            .filter { query.status == null || it.status == query.status }
            .filter { query.status != null || query.includeCompleted || it.status != TaskStatus.COMPLETED }
            .filter { query.status != null || query.includeArchived || it.status != TaskStatus.ARCHIVED }
            .filter { requestedDate == null || OccurrenceCalculator.occursOn(it, requestedDate) }
            .filter { query.search.isBlank() || it.title.contains(query.search, ignoreCase = true) }
            .toList()
        }.flowOn(Dispatchers.Default)
    }

    override fun observeTask(id: String): Flow<Task?> = dao.observeTask(id).map { it?.toModel() }
    override fun observeLists(): Flow<List<TaskList>> = dao.observeLists().map { rows -> rows.map { it.toModel() } }
    override fun observeTags(): Flow<List<Tag>> = dao.observeTags().map { rows -> rows.map { it.toModel() } }

    override fun observeEvents(month: LocalDate): Flow<List<CalendarEvent>> {
        val yearMonth = YearMonth.from(month)
        return dao.observeEvents(yearMonth.atDay(1).toEpochDay(), yearMonth.atEndOfMonth().toEpochDay())
            .map { rows -> rows.map { it.toModel() } }
    }

    override fun observeEvent(id: String): Flow<CalendarEvent?> = dao.observeEvent(id).map { it?.toModel() }

    override suspend fun create(task: Task) = dao.upsertTask(task.toEntity())
    override suspend fun createList(list: TaskList) = dao.upsertList(com.example.miuix.todo.core.database.TaskListEntity(list.id, list.name, list.color))
    override suspend fun updateList(list: TaskList) = dao.upsertList(com.example.miuix.todo.core.database.TaskListEntity(list.id, list.name, list.color))
    override suspend fun deleteList(id: String) { dao.deleteListAndMoveTasks(id) }
    override suspend fun createTag(tag: Tag) = dao.upsertTag(com.example.miuix.todo.core.database.TagEntity(tag.id, tag.name))
    override suspend fun updateTag(tag: Tag) = dao.upsertTag(com.example.miuix.todo.core.database.TagEntity(tag.id, tag.name))
    override suspend fun deleteTag(id: String) = dao.deleteTagAndUnassign(id)
    override suspend fun createEvent(event: CalendarEvent) = dao.upsertEvent(event.toEntity())
    override suspend fun updateEvent(event: CalendarEvent) = dao.upsertEvent(event.toEntity())
    override suspend fun deleteEvent(id: String) = dao.deleteEvent(id)
    override suspend fun update(task: Task) = dao.upsertTask(task.copy(updatedAt = LocalDateTime.now()).toEntity())
    override suspend fun complete(id: String, completed: Boolean) = dao.updateStatus(
        id = id,
        status = if (completed) TaskStatus.COMPLETED.name else TaskStatus.ACTIVE.name,
        updatedAt = System.currentTimeMillis(),
    )
    override suspend fun archive(id: String) = dao.updateStatus(id, TaskStatus.ARCHIVED.name, System.currentTimeMillis())
    override suspend fun delete(id: String) = dao.deleteTaskTree(id)
}
