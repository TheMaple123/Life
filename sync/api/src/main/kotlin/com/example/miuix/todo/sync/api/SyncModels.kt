package com.example.miuix.todo.sync.api

import com.example.miuix.todo.core.model.Task
import kotlinx.coroutines.flow.Flow

data class SyncCursor(val value: String? = null)

data class SyncChange(
    val entityId: String,
    val revision: Long,
    val deleted: Boolean,
    val task: Task? = null,
)

data class SyncPage(
    val changes: List<SyncChange>,
    val nextCursor: SyncCursor,
)

interface TodoSyncApi {
    suspend fun pull(cursor: SyncCursor): SyncPage
    suspend fun push(changes: List<SyncChange>): SyncCursor
}

interface SyncStateStore {
    val cursor: Flow<SyncCursor>
    suspend fun save(cursor: SyncCursor)
}
