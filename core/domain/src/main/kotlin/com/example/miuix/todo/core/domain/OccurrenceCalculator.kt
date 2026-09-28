package com.example.miuix.todo.core.domain

import com.example.miuix.todo.core.model.Task
import java.time.LocalDate

object OccurrenceCalculator {
    fun occursOn(task: Task, date: LocalDate): Boolean {
        val dueDate = task.dueDate ?: return false
        if (dueDate == date) return true
        return when (task.repeatRule) {
            "DAILY" -> date.isAfter(dueDate)
            "WEEKLY" -> date.isAfter(dueDate) && date.dayOfWeek == dueDate.dayOfWeek
            else -> false
        }
    }
}
