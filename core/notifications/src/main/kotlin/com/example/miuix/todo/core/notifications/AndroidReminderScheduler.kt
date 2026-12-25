package com.example.miuix.todo.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.domain.ReminderSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class AndroidReminderScheduler(context: Context) : ReminderScheduler {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)
    private val preferences by lazy { appContext.getSharedPreferences("reminders", Context.MODE_PRIVATE) }
    private val alarmMutex = Mutex()

    override suspend fun schedule(spec: ReminderSpec) = withContext(Dispatchers.IO) {
        alarmMutex.withLock {
            if (spec.triggerAtMillis > System.currentTimeMillis()) {
                setAlarm(spec)
                storeIds(currentIds() + spec.taskId)
            }
        }
    }

    private fun setAlarm(spec: ReminderSpec) {
        val operation = requireNotNull(pendingIntent(spec.taskId, spec.title, PendingIntent.FLAG_UPDATE_CURRENT, spec.habitId))
        if (alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, spec.triggerAtMillis, operation)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, spec.triggerAtMillis, operation)
        }
    }

    override suspend fun cancel(taskId: String) = withContext(Dispatchers.IO) {
        alarmMutex.withLock {
            cancelAlarm(taskId)
            storeIds(currentIds() - taskId)
        }
    }

    override suspend fun rescheduleAll(loadReminders: suspend () -> List<ReminderSpec>) = withContext(Dispatchers.IO) {
        alarmMutex.withLock {
            // Read inside the lock so a concurrent edit cannot apply an alarm before an older snapshot.
            val reminders = loadReminders()
            val now = System.currentTimeMillis()
            val scheduledIds = buildSet {
                reminders.filter { it.triggerAtMillis > now }.forEach { spec ->
                    setAlarm(spec)
                    add(spec.taskId)
                }
            }
            val previousIds = currentIds()
            (previousIds - scheduledIds).forEach(::cancelAlarm)
            if (previousIds != scheduledIds) storeIds(scheduledIds)
        }
    }

    suspend fun refreshHabit(habitId: String, loadReminder: suspend () -> ReminderSpec?) = withContext(Dispatchers.IO) {
        alarmMutex.withLock {
            val id = "habit:$habitId"
            val reminder = loadReminder()
            if (reminder != null && reminder.triggerAtMillis > System.currentTimeMillis()) {
                setAlarm(reminder)
                storeIds(currentIds() + id)
            } else {
                cancelAlarm(id)
                storeIds(currentIds() - id)
            }
        }
    }

    private fun cancelAlarm(taskId: String) {
        pendingIntent(taskId, "", PendingIntent.FLAG_NO_CREATE)?.let(alarmManager::cancel)
    }

    private fun storeIds(ids: Set<String>) {
        preferences.edit().putStringSet(KEY_TASK_IDS, ids).apply()
    }

    private fun currentIds(): Set<String> = preferences.getStringSet(KEY_TASK_IDS, emptySet()).orEmpty()

    private fun pendingIntent(taskId: String, title: String, mode: Int, habitId: String? = null): PendingIntent? = PendingIntent.getBroadcast(
        appContext,
        taskId.hashCode(),
        Intent(appContext, TaskReminderReceiver::class.java)
            .putExtra(TaskReminderReceiver.EXTRA_TASK_ID, taskId)
            .putExtra(TaskReminderReceiver.EXTRA_TITLE, title)
            .putExtra(TaskReminderReceiver.EXTRA_HABIT_ID, habitId),
        mode or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object { const val KEY_TASK_IDS = "scheduled_task_ids" }
}
