package com.example.miuix.todo.core.domain

import com.example.miuix.todo.core.model.Habit
import com.example.miuix.todo.core.model.HabitFrequency
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

fun Habit.isCycleCompleteOn(date: LocalDate): Boolean =
    durationDays?.let { !date.isBefore(startDate.plusDays(it.toLong())) } == true

fun Habit.isScheduledOn(date: LocalDate): Boolean {
    val day = ChronoUnit.DAYS.between(startDate, date)
    if (day < 0 || isCycleCompleteOn(date)) return false
    return when (frequency) {
        HabitFrequency.DAYS -> date.dayOfWeek.value in weekdays
        HabitFrequency.WEEKLY -> true
        HabitFrequency.INTERVAL -> day % intervalDays == 0L
    }
}

fun Habit.nextReminder(now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): ReminderSpec? {
    if (!active || reminderTimes.isEmpty()) return null
    val today = now.atZone(zone).toLocalDate()
    val firstDay = maxOf(today, startDate)
    val searchDays = if (frequency == HabitFrequency.INTERVAL) intervalDays else 7
    for (offset in 0..searchDays) {
        val day = firstDay.plusDays(offset.toLong())
        if (durationDays?.let { day >= startDate.plusDays(it.toLong()) } == true) break
        if (!isScheduledOn(day)) continue
        val trigger = reminderTimes.asSequence()
            .map { day.atTime(it).atZone(zone).toInstant() }
            .filter { it > now }
            .minOrNull() ?: continue
        return ReminderSpec(reminderId, title, trigger.toEpochMilli(), habitId = id)
    }
    return null
}

val Habit.reminderId: String get() = "habit:$id"
