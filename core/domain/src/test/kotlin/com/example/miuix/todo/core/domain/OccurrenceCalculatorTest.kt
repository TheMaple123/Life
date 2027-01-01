package com.example.miuix.todo.core.domain

import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskMode
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OccurrenceCalculatorTest {
    private val start = LocalDate.of(2026, 9, 27)

    @Test
    fun oneTimeTaskOnlyOccursOnDueDate() {
        val task = Task(listId = "inbox", title = "一次性任务", dueDate = start)

        assertTrue(OccurrenceCalculator.occursOn(task, start))
        assertFalse(OccurrenceCalculator.occursOn(task, start.plusDays(1)))
    }

    @Test
    fun dailyTaskOccursAfterStart() {
        val task = Task(listId = "inbox", title = "每日任务", dueDate = start, repeatRule = "DAILY")

        assertTrue(OccurrenceCalculator.occursOn(task, start.plusDays(30)))
        assertFalse(OccurrenceCalculator.occursOn(task, start.minusDays(1)))
    }

    @Test
    fun weeklyTaskKeepsWeekday() {
        val task = Task(listId = "inbox", title = "每周任务", dueDate = start, repeatRule = "WEEKLY")

        assertTrue(OccurrenceCalculator.occursOn(task, start.plusWeeks(2)))
        assertFalse(OccurrenceCalculator.occursOn(task, start.plusDays(1)))
    }
    @Test
    fun recordsNeverOccurOnCalendar() {
        val task = Task(listId = "inbox", title = "record", dueDate = start, mode = TaskMode.RECORD)
        assertFalse(OccurrenceCalculator.occursOn(task, start))
    }

    @Test
    fun deferredTasksBecomeAvailableOnTheirDate() {
        val task = Task(listId = "inbox", title = "later", dueDate = start, repeatRule = "DAILY", mode = TaskMode.LATER, availableDate = start.plusDays(2))
        assertFalse(task.isDeferred(start.plusDays(2)))
        assertTrue(task.isDeferred(start.plusDays(1)))
        assertFalse(OccurrenceCalculator.occursOn(task, start.plusDays(1)))
        assertTrue(OccurrenceCalculator.occursOn(task, start.plusDays(2)))
        assertTrue(task.copy(availableDate = null).isDeferred(start.plusYears(1)))
    }
}
