package com.example.miuix.todo.core.domain

import com.example.miuix.todo.core.model.Habit
import com.example.miuix.todo.core.model.HabitLog
import com.example.miuix.todo.core.model.HabitNote
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface HabitRepository {
    fun observeHabits(): Flow<List<Habit>>
    fun observeLogs(habitId: String): Flow<List<HabitLog>>
    fun observeNotes(habitId: String): Flow<List<HabitNote>>
    suspend fun saveNote(note: HabitNote)
    suspend fun getRemindedHabits(): List<Habit>
    suspend fun getHabit(id: String): Habit?
    suspend fun create(habit: Habit)
    suspend fun setProgress(habitId: String, date: LocalDate, count: Int, completed: Boolean)
    suspend fun delete(habitId: String)
}
