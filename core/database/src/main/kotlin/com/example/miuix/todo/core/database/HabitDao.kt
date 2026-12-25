package com.example.miuix.todo.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE active = 1 ORDER BY createdEpochDay DESC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE active = 1 AND reminderTimes != ''")
    suspend fun getRemindedHabits(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE active = 1 AND id = :id")
    suspend fun getHabit(id: String): HabitEntity?

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY epochDay DESC")
    fun observeLogs(habitId: String): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_notes WHERE habitId = :habitId ORDER BY epochDay DESC, rowid DESC")
    fun observeNotes(habitId: String): Flow<List<HabitNoteEntity>>

    @Upsert suspend fun upsertNote(note: HabitNoteEntity)
    @Upsert suspend fun upsertHabit(habit: HabitEntity)
    @Upsert suspend fun upsertLog(log: HabitLogEntity)

    @Query("UPDATE habits SET active = 0 WHERE id = :habitId")
    suspend fun deactivate(habitId: String)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND epochDay = :epochDay")
    suspend fun deleteLog(habitId: String, epochDay: Long)
}
