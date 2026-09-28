package com.example.miuix.todo.core.domain

import com.example.miuix.todo.core.model.Habit
import com.example.miuix.todo.core.model.HabitLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface HabitRepository {
    fun observeHabits(): Flow<List<Habit>>
    fun observeLogs(habitId: String): Flow<List<HabitLog>>
    suspend fun create(habit: Habit)
    suspend fun toggle(habitId: String, date: LocalDate, completed: Boolean)
    suspend fun delete(habitId: String)
}
