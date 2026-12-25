package com.example.miuix.todo.core.data

import com.example.miuix.todo.core.database.HabitDao
import com.example.miuix.todo.core.database.HabitLogEntity
import com.example.miuix.todo.core.domain.HabitRepository
import com.example.miuix.todo.core.model.Habit
import com.example.miuix.todo.core.model.HabitLog
import com.example.miuix.todo.core.model.HabitNote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class RoomHabitRepository(private val dao: HabitDao) : HabitRepository {
    override fun observeHabits(): Flow<List<Habit>> = dao.observeHabits().map { rows -> rows.map { it.toModel() } }
    override fun observeLogs(habitId: String): Flow<List<HabitLog>> = dao.observeLogs(habitId).map { rows -> rows.map { it.toModel() } }
    override fun observeNotes(habitId: String): Flow<List<HabitNote>> =
        dao.observeNotes(habitId).map { rows -> rows.map { it.toModel() } }
    override suspend fun saveNote(note: HabitNote) = dao.upsertNote(note.toEntity())
    override suspend fun getRemindedHabits(): List<Habit> = dao.getRemindedHabits().map { it.toModel() }
    override suspend fun getHabit(id: String): Habit? = dao.getHabit(id)?.toModel()
    override suspend fun create(habit: Habit) = dao.upsertHabit(habit.toEntity())
    override suspend fun setProgress(habitId: String, date: LocalDate, count: Int, completed: Boolean) {
        if (count > 0) dao.upsertLog(HabitLogEntity(habitId, date.toEpochDay(), completed, count))
        else dao.deleteLog(habitId, date.toEpochDay())
    }
    override suspend fun delete(habitId: String) = dao.deactivate(habitId)
}
