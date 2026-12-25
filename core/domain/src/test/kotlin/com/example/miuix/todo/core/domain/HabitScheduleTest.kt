package com.example.miuix.todo.core.domain

import com.example.miuix.todo.core.model.Habit
import com.example.miuix.todo.core.model.HabitFrequency
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitScheduleTest {
    private val monday = LocalDate.of(2026, 12, 14)
    private val habit = Habit(
        title = "Read",
        startDate = monday,
        weekdays = setOf(1, 3),
        reminderTimes = setOf(LocalTime.of(9, 0), LocalTime.of(18, 0)),
    )

    @Test
    fun weekdayRemindersUseNextTimeThenNextSelectedDay() {
        assertEquals(monday.atTime(18, 0).toInstant(ZoneOffset.UTC).toEpochMilli(), habit.reminderAfter(monday, 10))
        assertEquals(monday.plusDays(2).atTime(9, 0).toInstant(ZoneOffset.UTC).toEpochMilli(), habit.reminderAfter(monday, 18))
    }

    @Test
    fun intervalStartsOnChosenDateAndEndsAfterDuration() {
        val interval = habit.copy(frequency = HabitFrequency.INTERVAL, intervalDays = 3, durationDays = 4)
        val thursday = monday.plusDays(3)
        assertFalse(interval.isScheduledOn(monday.minusDays(3)))
        assertFalse(interval.isScheduledOn(monday.plusDays(2)))
        assertTrue(interval.isScheduledOn(thursday))
        assertEquals(thursday.atTime(9, 0).toInstant(ZoneOffset.UTC).toEpochMilli(), interval.reminderAfter(monday, 18))
        assertNull(interval.reminderAfter(thursday, 18))
    }

    @Test
    fun weeklyTargetAllowsCheckInOnAnyDayWithinPeriod() {
        val weekly = habit.copy(frequency = HabitFrequency.WEEKLY, weeklyTarget = 3, durationDays = 2)
        assertTrue(weekly.isScheduledOn(monday.plusDays(1)))
        assertFalse(weekly.isScheduledOn(monday.plusDays(2)))
        assertNull(weekly.copy(active = false).reminderAfter(monday, 0))
    }

    @Test
    fun completedCycleCanRestartFromItsNewStartDate() {
        val cycle = habit.copy(weekdays = (1..7).toSet(), durationDays = 7)
        val lastCycleDay = monday.plusDays(6)
        val nextCycleStart = monday.plusDays(7)

        assertTrue(cycle.isScheduledOn(lastCycleDay))
        assertFalse(cycle.isCycleCompleteOn(lastCycleDay))
        assertFalse(cycle.isScheduledOn(nextCycleStart))
        assertTrue(cycle.isCycleCompleteOn(nextCycleStart))

        val nextCycle = cycle.copy(startDate = nextCycleStart)
        assertFalse(nextCycle.isCycleCompleteOn(nextCycleStart))
        assertTrue(nextCycle.isScheduledOn(nextCycleStart))
        assertTrue(nextCycle.isScheduledOn(nextCycleStart.plusDays(6)))
        assertFalse(nextCycle.isScheduledOn(nextCycleStart.plusDays(7)))
    }

    private fun Habit.reminderAfter(date: LocalDate, hour: Int): Long? =
        nextReminder(date.atTime(hour, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC)?.triggerAtMillis
}
