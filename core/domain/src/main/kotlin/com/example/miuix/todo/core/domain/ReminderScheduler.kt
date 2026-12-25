package com.example.miuix.todo.core.domain

data class ReminderSpec(
    val taskId: String,
    val title: String,
    val triggerAtMillis: Long,
    val habitId: String? = null,
)

interface ReminderScheduler {
    suspend fun schedule(spec: ReminderSpec)
    suspend fun cancel(taskId: String)
    suspend fun rescheduleAll(loadReminders: suspend () -> List<ReminderSpec>)
}
