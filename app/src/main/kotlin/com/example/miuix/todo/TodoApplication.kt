package com.example.miuix.todo

import android.app.Application
import com.example.miuix.todo.core.data.RoomTaskRepository
import com.example.miuix.todo.core.data.RoomHabitRepository
import com.example.miuix.todo.core.data.SharedPreferencesSettingsRepository
import com.example.miuix.todo.core.database.TodoDatabase
import com.example.miuix.todo.core.database.seedDefaults
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.domain.HabitRepository
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.domain.AppSettingsRepository
import com.example.miuix.todo.core.notifications.AndroidReminderScheduler
import com.example.miuix.todo.sync.api.NoopSyncApi
import com.example.miuix.todo.sync.api.TodoSyncApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import com.example.miuix.todo.core.domain.ReminderSpec
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.TaskStatus
import java.time.ZoneId

class TodoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(application: Application) {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val database = TodoDatabase.create(application)

    val taskRepository: TaskRepository = RoomTaskRepository(database.taskDao())
    val habitRepository: HabitRepository = RoomHabitRepository(database.habitDao())
    val settingsRepository: AppSettingsRepository = SharedPreferencesSettingsRepository(application)
    val reminderScheduler: ReminderScheduler = AndroidReminderScheduler(application)
    val syncApi: TodoSyncApi = NoopSyncApi()

    init {
        applicationScope.launch { database.taskDao().seedDefaults() }
        applicationScope.launch {
            val reminders = taskRepository.observeTasks(TaskQuery(includeCompleted = true, includeArchived = true)).first()
                .asSequence()
                .filter { it.status == TaskStatus.ACTIVE }
                .mapNotNull { task -> task.reminderAt?.let { at ->
                    ReminderSpec(task.id, task.title, at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                } }.toList()
            reminderScheduler.rescheduleAll(reminders)
        }
    }
}
