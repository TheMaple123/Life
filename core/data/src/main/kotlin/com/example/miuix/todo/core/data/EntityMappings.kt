package com.example.miuix.todo.core.data

import com.example.miuix.todo.core.database.CalendarEventEntity
import com.example.miuix.todo.core.database.TaskEntity
import com.example.miuix.todo.core.database.TaskListEntity
import com.example.miuix.todo.core.database.TagEntity
import com.example.miuix.todo.core.database.HabitEntity
import com.example.miuix.todo.core.database.HabitLogEntity
import com.example.miuix.todo.core.database.HabitNoteEntity
import com.example.miuix.todo.core.model.CalendarEvent
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskList
import com.example.miuix.todo.core.model.TaskMode
import com.example.miuix.todo.core.model.TaskPriority
import com.example.miuix.todo.core.model.TaskStatus
import com.example.miuix.todo.core.model.Tag
import com.example.miuix.todo.core.model.Habit
import com.example.miuix.todo.core.model.HabitFrequency
import com.example.miuix.todo.core.model.HabitLog
import com.example.miuix.todo.core.model.HabitNote
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

private val zone: ZoneId get() = ZoneId.systemDefault()
private fun LocalDateTime.toEpochMillis(): Long = atZone(zone).toInstant().toEpochMilli()
private fun Long.toLocalDateTime(): LocalDateTime = LocalDateTime.ofInstant(Instant.ofEpochMilli(this), zone)

internal fun Task.toEntity() = TaskEntity(
    id = id, listId = listId, parentId = parentId, title = title, note = note,
    status = status.name, priority = priority.name, dueEpochDay = dueDate?.toEpochDay(),
    dueEpochMillis = dueTime?.toEpochMillis(), repeatRule = repeatRule,
    tagIds = tagIds.joinToString(","), reminderEpochMillis = reminderAt?.toEpochMillis(),
    createdEpochMillis = createdAt.toEpochMillis(), updatedEpochMillis = updatedAt.toEpochMillis(),
    mode = mode.name, availableEpochDay = availableDate?.toEpochDay(), showCountdown = showCountdown,
)

internal fun TaskEntity.toModel() = Task(
    id = id, listId = listId, parentId = parentId, title = title, note = note,
    status = TaskStatus.valueOf(status), priority = TaskPriority.valueOf(priority),
    dueDate = dueEpochDay?.let(LocalDate::ofEpochDay), dueTime = dueEpochMillis?.toLocalDateTime(),
    repeatRule = repeatRule, tagIds = tagIds.split(',').filter(String::isNotBlank).toSet(),
    reminderAt = reminderEpochMillis?.toLocalDateTime(), createdAt = createdEpochMillis.toLocalDateTime(),
    updatedAt = updatedEpochMillis.toLocalDateTime(),
    mode = TaskMode.valueOf(mode), availableDate = availableEpochDay?.let(LocalDate::ofEpochDay), showCountdown = showCountdown,
)

internal fun TaskListEntity.toModel() = TaskList(id = id, name = name, color = color)
internal fun TagEntity.toModel() = Tag(id = id, name = name)
internal fun CalendarEventEntity.toModel() = CalendarEvent(id = id, title = title, date = LocalDate.ofEpochDay(epochDay), allDay = allDay, color = color)
internal fun CalendarEvent.toEntity() = CalendarEventEntity(id = id, title = title, epochDay = date.toEpochDay(), allDay = allDay, color = color)
internal fun HabitEntity.toModel() = Habit(
    id = id, title = title, weekdays = weekdays.split(',').mapNotNull(String::toIntOrNull).toSet(),
    active = active, createdAt = LocalDate.ofEpochDay(createdEpochDay),
    frequency = HabitFrequency.valueOf(frequency), weeklyTarget = weeklyTarget, intervalDays = intervalDays,
    dailyGoal = dailyGoal, startDate = LocalDate.ofEpochDay(startEpochDay ?: createdEpochDay),
    durationDays = durationDays,
    reminderTimes = reminderTimes.split(',').mapNotNull(String::toLongOrNull).map(LocalTime::ofSecondOfDay).toSet(),
)

internal fun Habit.toEntity() = HabitEntity(
    id = id, title = title, weekdays = weekdays.sorted().joinToString(","), active = active,
    createdEpochDay = createdAt.toEpochDay(), frequency = frequency.name, weeklyTarget = weeklyTarget,
    intervalDays = intervalDays, dailyGoal = dailyGoal, startEpochDay = startDate.toEpochDay(),
    durationDays = durationDays, reminderTimes = reminderTimes.sorted().joinToString(",") { it.toSecondOfDay().toString() },
)

internal fun HabitLogEntity.toModel() = HabitLog(habitId, LocalDate.ofEpochDay(epochDay), completed, count)
internal fun HabitNoteEntity.toModel() = HabitNote(id, habitId, LocalDate.ofEpochDay(epochDay), text)
internal fun HabitNote.toEntity() = HabitNoteEntity(id, habitId, date.toEpochDay(), text)
