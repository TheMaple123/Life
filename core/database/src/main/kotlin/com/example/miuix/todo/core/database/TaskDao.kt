package com.example.miuix.todo.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY dueEpochDay, createdEpochMillis")
    fun observeTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    fun observeTask(id: String): Flow<TaskEntity?>

    @Query("SELECT * FROM task_lists ORDER BY name")
    fun observeLists(): Flow<List<TaskListEntity>>

    @Query("SELECT * FROM tags ORDER BY name")
    fun observeTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM calendar_events WHERE epochDay BETWEEN :startEpochDay AND :endEpochDay ORDER BY epochDay")
    fun observeEvents(startEpochDay: Long, endEpochDay: Long): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events WHERE id = :id LIMIT 1")
    fun observeEvent(id: String): Flow<CalendarEventEntity?>

    @Upsert suspend fun upsertTask(task: TaskEntity)
    @Upsert suspend fun upsertLists(lists: List<TaskListEntity>)
    @Upsert suspend fun upsertTag(tag: TagEntity)
    @Upsert suspend fun upsertEvents(events: List<CalendarEventEntity>)
    @Upsert suspend fun upsertEvent(event: CalendarEventEntity)

    @Query("UPDATE tasks SET status = :status, updatedEpochMillis = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, updatedAt: Long)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTask(id: String)

    @Query("DELETE FROM tasks WHERE id = :id OR parentId = :id")
    suspend fun deleteTaskTree(id: String)

    @Query("DELETE FROM calendar_events WHERE id = :id")
    suspend fun deleteEvent(id: String)

    @Query("SELECT COUNT(*) FROM task_lists")
    suspend fun listCount(): Int

    @Query("SELECT COUNT(*) FROM tags")
    suspend fun tagCount(): Int
}
