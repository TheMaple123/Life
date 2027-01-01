package com.example.miuix.todo.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.example.miuix.todo.core.model.INBOX_LIST_ID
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
    @Upsert suspend fun upsertList(list: TaskListEntity)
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

    @Query("SELECT id FROM task_lists WHERE id != :excludedId ORDER BY CASE WHEN id = :inboxId THEN 0 ELSE 1 END, name LIMIT 1")
    suspend fun findReplacementListId(excludedId: String, inboxId: String): String?

    @Query("UPDATE tasks SET listId = :replacementId WHERE listId = :deletedId")
    suspend fun moveTasksToList(deletedId: String, replacementId: String)

    @Query("DELETE FROM task_lists WHERE id = :id")
    suspend fun deleteListRow(id: String)

    @Query("SELECT * FROM tasks")
    suspend fun getTasks(): List<TaskEntity>

    @Query("SELECT id, title, reminderEpochMillis FROM tasks WHERE status = 'ACTIVE' AND mode != 'RECORD' AND reminderEpochMillis > :now")
    suspend fun getUpcomingReminders(now: Long): List<ScheduledTaskReminder>

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteTagRow(id: String)

    @Transaction
    suspend fun deleteListAndMoveTasks(id: String): Boolean {
        if (id == INBOX_LIST_ID) return false
        val replacementId = findReplacementListId(id, INBOX_LIST_ID) ?: return false
        moveTasksToList(deletedId = id, replacementId = replacementId)
        deleteListRow(id)
        return true
    }

    @Transaction
    suspend fun deleteTagAndUnassign(id: String) {
        getTasks().forEach { task ->
            val updatedTagIds = task.tagIds
                .split(',')
                .filter(String::isNotBlank)
                .filterNot { it == id }
                .joinToString(",")
            if (updatedTagIds != task.tagIds) upsertTask(task.copy(tagIds = updatedTagIds))
        }
        deleteTagRow(id)
    }
}

data class ScheduledTaskReminder(val id: String, val title: String, val reminderEpochMillis: Long)
