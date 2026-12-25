package com.example.miuix.todo.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

interface HabitReminderHost {
    suspend fun refreshHabitReminder(habitId: String)
}

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: return
        val habitId = intent.getStringExtra(EXTRA_HABIT_ID)
        val host = context.applicationContext as? HabitReminderHost
        if (habitId != null && host != null) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    host.refreshHabitReminder(habitId)
                } finally {
                    pending.finish()
                }
            }
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "待办提醒" }
        val manager = context.getSystemService(NotificationManager::class.java)
        val channelId = if (habitId == null) CHANNEL_ID else "habit_reminders"
        manager.createNotificationChannel(
            NotificationChannel(channelId, if (habitId == null) "任务提醒" else "习惯提醒", NotificationManager.IMPORTANCE_HIGH)
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(if (habitId == null) "任务时间到了" else "到习惯打卡时间了")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(taskId.hashCode(), notification)
    }

    companion object {
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_TITLE = "title"
        const val EXTRA_HABIT_ID = "habit_id"
        private const val CHANNEL_ID = "task_reminders"
    }
}
