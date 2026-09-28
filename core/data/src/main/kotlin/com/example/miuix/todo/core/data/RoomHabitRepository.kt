package com.example.miuix.todo.core.data

import com.example.miuix.todo.core.database.HabitDao
import com.example.miuix.todo.core.domain.HabitRepository
import com.example.miuix.todo.core.model.Habit
import com.example.miuix.todo.core.model.HabitLog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class RoomHabitRepository(private val dao: HabitDao) : HabitRepository {
    override fun observeHabits(): Flow<List<Habit>> = dao.observeHabits().map { rows -> rows.map { it.toModel() } }
    override fun observeLogs(habitId: String): Flow<List<HabitLog>> = dao.observeLogs(habitId).map { rows -> rows.map { it.toModel() } }
    override suspend fun create(habit: Habit) = dao.upsertHabit(habit.toEntity())
    override suspend fun toggle(habitId: String, date: LocalDate, completed: Boolean) {
        if (completed) dao.upsertLog(com.example.miuix.todo.core.database.HabitLogEntity(habitId, date.toEpochDay(), true))
        else dao.deleteLog(habitId, date.toEpochDay())
    }
    override suspend fun delete(habitId: String) = dao.deactivate(habitId)
}
