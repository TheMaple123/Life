package com.example.miuix.todo

import android.app.Application
import android.util.Log
import androidx.annotation.MainThread
import com.example.miuix.todo.core.data.RoomHabitRepository
import com.example.miuix.todo.core.data.RoomTaskRepository
import com.example.miuix.todo.core.data.SharedPreferencesSettingsRepository
import com.example.miuix.todo.core.database.TodoDatabase
import com.example.miuix.todo.core.domain.AppSettingsRepository
import com.example.miuix.todo.core.domain.HabitRepository
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.domain.ReminderSpec
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.domain.nextReminder
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.notifications.AndroidReminderScheduler
import com.example.miuix.todo.core.notifications.HabitReminderHost
import com.example.miuix.todo.sync.api.NoopSyncApi
import com.example.miuix.todo.sync.api.TodoSyncApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TodoApplication : Application(), HabitReminderHost {
    val container by lazy { AppContainer(this) }
    override suspend fun refreshHabitReminder(habitId: String) = container.refreshHabitReminder(habitId)
}

class AppContainer(application: Application) {
    private val appContext = application.applicationContext
    private val database by lazy { TodoDatabase.create(appContext) }
    private val taskRepository by lazy { RoomTaskRepository(database.taskDao()) }
    private val habitRepository by lazy { RoomHabitRepository(database.habitDao()) }
    private val reminderScheduler by lazy { AndroidReminderScheduler(appContext) }
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var launchReminderRestore: Job? = null
    val syncApi: TodoSyncApi by lazy { NoopSyncApi() }

    private val homeTasks by lazy {
        taskRepository.observeTasks(TaskQuery(includeCompleted = true, includeArchived = true)).shareIn(
            appScope,
            SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000, replayExpirationMillis = 0),
            replay = 1,
        )
    }

    private val uiDependencies by lazy {
        UiDependencies(
            taskRepository = taskRepository,
            homeTasks = homeTasks,
            habitRepository = habitRepository,
            reminderScheduler = reminderScheduler,
            settingsRepository = SharedPreferencesSettingsRepository(appContext),
        )
    }

    // Creates the Room facade without opening the database. SharedPreferences reads may block.
    suspend fun prepareUi(): UiDependencies = withContext(Dispatchers.IO) { uiDependencies }

    @MainThread
    fun restoreRemindersAfterLaunch() {
        // A force stop clears Android alarms; restore once per foreground process.
        if (launchReminderRestore == null) {
            launchReminderRestore = appScope.launch { restoreReminders() }
        }
    }

    suspend fun restoreReminders() {
        try {
            reminderScheduler.rescheduleAll {
                database.taskDao().getUpcomingReminders(System.currentTimeMillis()).map { row ->
                    ReminderSpec(row.id, row.title, row.reminderEpochMillis)
                } + habitRepository.getRemindedHabits().mapNotNull { it.nextReminder() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("TodoReminders", "Unable to restore scheduled reminders", e)
        }
    }

    suspend fun refreshHabitReminder(habitId: String) {
        try {
            reminderScheduler.refreshHabit(habitId) { habitRepository.getHabit(habitId)?.nextReminder() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("TodoReminders", "Unable to schedule the next habit reminder", e)
        }
    }
}

data class UiDependencies(
    val taskRepository: TaskRepository,
    val homeTasks: Flow<List<Task>>,
    val habitRepository: HabitRepository,
    val reminderScheduler: ReminderScheduler,
    val settingsRepository: AppSettingsRepository,
)
