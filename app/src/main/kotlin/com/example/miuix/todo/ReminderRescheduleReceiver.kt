package com.example.miuix.todo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as TodoApplication
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.container.restoreReminders()
            } finally {
                pending.finish()
            }
        }
    }
}
