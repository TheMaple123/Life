package com.example.miuix.todo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.TaskStatus
import java.time.ZoneId

class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as TodoApplication
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val tasks = app.container.taskRepository.observeTasks(
                    TaskQuery(includeCompleted = true, includeArchived = true)
                ).first()
                val reminders = tasks.asSequence()
                    .filter { it.status == TaskStatus.ACTIVE }
                    .mapNotNull { task ->
                        task.reminderAt?.let { at ->
                            com.example.miuix.todo.core.domain.ReminderSpec(
                                taskId = task.id,
                                title = task.title,
                                triggerAtMillis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                            )
                        }
                    }.toList()
                app.container.reminderScheduler.rescheduleAll(reminders)
            } finally {
                pending.finish()
            }
        }
    }
}
