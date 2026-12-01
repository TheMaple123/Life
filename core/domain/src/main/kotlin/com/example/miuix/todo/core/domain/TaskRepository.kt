package com.example.miuix.todo.core.domain

import com.example.miuix.todo.core.model.CalendarEvent
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskList
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.Tag
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface TaskRepository {
    fun observeTasks(query: TaskQuery = TaskQuery()): Flow<List<Task>>
    fun observeTask(id: String): Flow<Task?>
    fun observeLists(): Flow<List<TaskList>>
    fun observeTags(): Flow<List<Tag>>
    fun observeEvents(month: LocalDate): Flow<List<CalendarEvent>>
    fun observeEvent(id: String): Flow<CalendarEvent?>
    suspend fun create(task: Task)
    suspend fun createList(list: TaskList)
    suspend fun updateList(list: TaskList)
    suspend fun deleteList(id: String)
    suspend fun createTag(tag: Tag)
    suspend fun updateTag(tag: Tag)
    suspend fun deleteTag(id: String)
    suspend fun createEvent(event: CalendarEvent)
    suspend fun updateEvent(event: CalendarEvent)
    suspend fun deleteEvent(id: String)
    suspend fun update(task: Task)
    suspend fun complete(id: String, completed: Boolean)
    suspend fun archive(id: String)
    suspend fun delete(id: String)
}
