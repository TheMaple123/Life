package com.example.miuix.todo.sync.api

class NoopSyncApi : TodoSyncApi {
    override suspend fun pull(cursor: SyncCursor) = SyncPage(emptyList(), cursor)
    override suspend fun push(changes: List<SyncChange>) = SyncCursor()
}
