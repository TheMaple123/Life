package com.example.miuix.todo.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.domain.ReminderSpec

class AndroidReminderScheduler(context: Context) : ReminderScheduler {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(AlarmManager::class.java)
    private val preferences = appContext.getSharedPreferences("reminders", Context.MODE_PRIVATE)

    override suspend fun schedule(spec: ReminderSpec) {
        if (spec.triggerAtMillis <= System.currentTimeMillis()) return
        val operation = requireNotNull(pendingIntent(spec.taskId, spec.title, PendingIntent.FLAG_UPDATE_CURRENT))
        if (alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, spec.triggerAtMillis, operation)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, spec.triggerAtMillis, operation)
        }
        preferences.edit().putStringSet(KEY_TASK_IDS, currentIds() + spec.taskId).apply()
    }

    override suspend fun cancel(taskId: String) {
        pendingIntent(taskId, "", PendingIntent.FLAG_NO_CREATE)?.let(alarmManager::cancel)
        preferences.edit().putStringSet(KEY_TASK_IDS, currentIds() - taskId).apply()
    }

    override suspend fun rescheduleAll(reminders: List<ReminderSpec>) {
        currentIds().forEach { id -> pendingIntent(id, "", PendingIntent.FLAG_NO_CREATE)?.let(alarmManager::cancel) }
        preferences.edit().putStringSet(KEY_TASK_IDS, emptySet()).apply()
        reminders.asSequence().filter { it.triggerAtMillis > System.currentTimeMillis() }.forEach { schedule(it) }
    }

    private fun currentIds(): Set<String> = preferences.getStringSet(KEY_TASK_IDS, emptySet()).orEmpty()

    private fun pendingIntent(taskId: String, title: String, mode: Int): PendingIntent? = PendingIntent.getBroadcast(
        appContext,
        taskId.hashCode(),
        Intent(appContext, TaskReminderReceiver::class.java)
            .putExtra(TaskReminderReceiver.EXTRA_TASK_ID, taskId)
            .putExtra(TaskReminderReceiver.EXTRA_TITLE, title),
        mode or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object { const val KEY_TASK_IDS = "scheduled_task_ids" }
}
