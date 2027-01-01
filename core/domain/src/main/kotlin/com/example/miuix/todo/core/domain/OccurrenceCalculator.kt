package com.example.miuix.todo.core.domain

import com.example.miuix.todo.core.model.Task
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

object OccurrenceCalculator {
    fun occursOn(task: Task, date: LocalDate): Boolean {
        if (task.isRecord || task.isDeferred(date)) return false
        val dueDate = task.dueDate ?: return false
        if (dueDate == date) return true
        return when (task.repeatRule) {
            "DAILY" -> date.isAfter(dueDate)
            "WEEKLY" -> date.isAfter(dueDate) && date.dayOfWeek == dueDate.dayOfWeek
            else -> false
        }
    }
}

fun Task.effectiveDeadline(now: LocalDateTime): LocalDateTime? {
    val initial = dueTime ?: dueDate?.atTime(LocalTime.MAX) ?: return null
    val today = now.toLocalDate()
    if (!initial.toLocalDate().isBefore(today)) return initial
    val date = when (repeatRule) {
        "DAILY" -> today
        "WEEKLY" -> {
            val daysSinceStart = ChronoUnit.DAYS.between(initial.toLocalDate(), today)
            today.plusDays((7L - daysSinceStart % 7L) % 7L)
        }
        else -> return initial
    }
    return date.atTime(initial.toLocalTime())
}
