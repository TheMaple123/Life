package com.example.miuix.todo.feature.home

import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskStatus
import com.example.miuix.todo.core.model.TaskMode
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeOverviewTest {
    private val now = LocalDateTime.of(2026, 12, 29, 12, 0)
    private fun task(id: String, deadline: LocalDateTime? = null) = Task(
        id = id, listId = "inbox", title = id,
        dueDate = deadline?.toLocalDate(), dueTime = deadline,
    )

    @Test
    fun `deadline boundaries distinguish overdue and upcoming`() {
        val overview = listOf(
            task("past", now.minusSeconds(1)),
            task("now", now),
            task("limit", now.plusHours(24)),
            task("later", now.plusHours(24).plusSeconds(1)),
            task("undated"),
        ).toOverview(now)
        assertEquals(1, overview.overdue)
        assertEquals(2, overview.dueSoon)
        assertEquals(listOf("past", "now", "limit", "later"), overview.upcomingTasks.map { it.id })
    }

    @Test
    fun `daily and weekly old dates project to current occurrence`() {
        val daily = task("daily", now.minusDays(10).plusHours(1)).copy(repeatRule = "DAILY")
        val weekly = task("weekly", now.minusDays(8).plusHours(2)).copy(repeatRule = "WEEKLY")
        val overview = listOf(daily, weekly).toOverview(now)
        assertEquals(0, overview.overdue)
        assertEquals(now.plusHours(1), overview.upcomingTasks.first().dueTime)
        assertEquals(now.plusDays(6).plusHours(2), overview.upcomingTasks.last().dueTime)
    }

    @Test
    fun `completed archived and child tasks do not trigger warning`() {
        val expired = task("expired", now.minusDays(1))
        val overview = listOf(
            expired.copy(status = TaskStatus.COMPLETED),
            expired.copy(id = "archived", status = TaskStatus.ARCHIVED),
            expired.copy(id = "child", parentId = "parent"),
        ).toOverview(now)
        assertEquals(1, overview.total)
        assertEquals(1, overview.completed)
        assertEquals(0, overview.activeCount)
        assertEquals(0, overview.overdue)
    }

    @Test
    fun `date only expires at end of day`() {
        val item = task("date").copy(dueDate = now.toLocalDate())
        val overview = listOf(item).toOverview(now)
        assertEquals(0, overview.overdue)
        assertEquals(1, overview.dueSoon)
        assertEquals(null, overview.upcomingTasks.first().dueTime)
    }
    @Test
    fun `records are excluded and deferred tasks become available on their date`() {
        val deferred = task("later").copy(mode = TaskMode.LATER, availableDate = now.toLocalDate().plusDays(1))
        val someday = task("someday").copy(mode = TaskMode.LATER)
        val record = task("record", now.minusDays(1)).copy(mode = TaskMode.RECORD)
        val overview = listOf(deferred, someday, record).toOverview(now)
        assertEquals(2, overview.activeCount)
        assertEquals(0, overview.overdue)
        assertEquals(emptyList<String>(), overview.upcomingTasks.map { it.id })
        assertEquals(listOf("later"), listOf(deferred, someday, record).toOverview(now.plusDays(1)).upcomingTasks.map { it.id })
    }
}
