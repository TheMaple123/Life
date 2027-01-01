package com.example.miuix.todo.feature.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.domain.ReminderSpec
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskStatus
import com.example.miuix.todo.core.model.TaskMode
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/** Serializes edits and terminal actions so an older write cannot undo a newer one. */
internal class TaskEditQueue(
    private val repository: TaskRepository,
    private val scheduler: ReminderScheduler,
    initial: Task,
) : ViewModel() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val operations = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private val retries = Channel<Unit>(Channel.CONFLATED)
    private var task = initial
    private var cleared = false

    var failed by mutableStateOf(false)
        private set

    init {
        scope.launch {
            for (operation in operations) {
                while (true) {
                    try {
                        operation()
                        failed = false
                        break
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        failed = true
                        if (cleared) break
                        retries.receive()
                    }
                }
            }
        }
    }

    fun update(change: (Task) -> Task) {
        operations.trySend {
            val next = change(task)
            val reminderChanged = task.reminderAt != next.reminderAt || task.status != next.status || task.mode != next.mode ||
                (task.title != next.title && next.reminderAt != null && next.status == TaskStatus.ACTIVE)
            repository.update(next)
            if (reminderChanged) {
                scheduler.cancel(next.id)
                next.reminderAt?.takeIf { next.status == TaskStatus.ACTIVE && next.mode != TaskMode.RECORD && it.isAfter(LocalDateTime.now()) }?.let {
                    scheduler.schedule(ReminderSpec(next.id, next.title, it.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()))
                }
            }
            task = next
        }
    }

    fun addChild(title: String) {
        val id = java.util.UUID.randomUUID().toString()
        operations.trySend { repository.create(Task(id = id, listId = task.listId, parentId = task.id, title = title, dueDate = task.dueDate)) }
    }

    fun afterPending(action: suspend () -> Unit) { operations.trySend(action) }
    fun retry() { retries.trySend(Unit) }
    override fun onCleared() {
        cleared = true
        retries.trySend(Unit)
        operations.close()
    }
}
