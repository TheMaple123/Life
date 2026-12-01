package com.example.miuix.todo.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.designsystem.SectionTitle
import com.example.miuix.todo.core.designsystem.TaskRow
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.TaskStatus
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior

private val WeekdayLabels = listOf("一", "二", "三", "四", "五", "六", "日")

@Composable
fun CalendarScreen(repository: TaskRepository, onEditTask: (String) -> Unit, onEditEvent: (String) -> Unit = {}) {
    var month by remember { mutableStateOf(java.time.YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(java.time.LocalDate.now()) }
    val tasks by repository.observeTasks(TaskQuery(date = selectedDate, includeCompleted = true)).collectAsStateWithLifecycle(emptyList())
    val monthTasks by repository.observeTasks(TaskQuery(includeCompleted = true)).collectAsStateWithLifecycle(emptyList())
    val monthEvents by repository.observeEvents(month.atDay(1)).collectAsStateWithLifecycle(emptyList())
    val days = remember(month) { month.atDay(1).let { first -> List(42) { first.minusDays(first.dayOfWeek.value.toLong() - 1).plusDays(it.toLong()) } } }
    val weeks = remember(days) { days.chunked(7) }
    val taskDates = remember(monthTasks) { monthTasks.asSequence().mapNotNull { it.dueDate }.toSet() }
    val eventDates = remember(monthEvents) { monthEvents.asSequence().map { it.date }.toSet() }
    val selectedEvents = remember(monthEvents, selectedDate) { monthEvents.filter { it.date == selectedDate } }
    val scrollBehavior = MiuixScrollBehavior()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TodoTopAppBar(title = "日历", scrollBehavior = scrollBehavior) },
    ) { padding ->
        LazyColumn(contentPadding = PaddingValues(bottom = 0.dp), modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection).padding(padding).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                        IconButton(onClick = {
                            month = month.minusMonths(1)
                            selectedDate = month.atDay(1)
                        }) { Icon(Icons.Rounded.ChevronLeft, "上个月") }
                        Text("${month.year}年${month.monthValue}月", modifier = Modifier.weight(1f), color = MiuixTheme.colorScheme.onSurface)
                        TextButton(text = "今天", onClick = {
                            month = java.time.YearMonth.now()
                            selectedDate = java.time.LocalDate.now()
                        })
                        IconButton(onClick = {
                            month = month.plusMonths(1)
                            selectedDate = month.atDay(1)
                        }) { Icon(Icons.Rounded.ChevronRight, "下个月") }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        WeekdayLabels.forEach { Text(it, modifier = Modifier.weight(1f).padding(vertical = 8.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                    }
                    Column(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                        weeks.forEach { week ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                week.forEach { day ->
                                    val selected = day == selectedDate
                                    val inMonth = day.year == month.year && day.month == month.month
                                    val hasTask = day in taskDates
                                    val hasEvent = day in eventDates
                                    Box(modifier = Modifier.weight(1f).aspectRatio(1f).padding(3.dp).clip(CircleShape).background(if (selected) MiuixTheme.colorScheme.primary else Color.Transparent).clickable { selectedDate = day }, contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(day.dayOfMonth.toString(), color = if (selected) MiuixTheme.colorScheme.onPrimary else if (inMonth) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                            if (hasTask || hasEvent) {
                                                Box(modifier = Modifier.clip(CircleShape).background(if (selected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.primary).padding(2.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { SectionTitle("${selectedDate.monthValue}月${selectedDate.dayOfMonth}日") }
            items(tasks, key = { it.id }) { task -> TaskRow(task.title, task.status == TaskStatus.COMPLETED, task.priority, task.dueDate?.toString(), onToggle = { }, onClick = { onEditTask(task.id) }) }
            items(selectedEvents, key = { it.id }) { event ->
                Card(modifier = Modifier.fillMaxWidth().clickable { onEditEvent(event.id) }) {
                    Text(event.title, modifier = Modifier.padding(16.dp))
                }
            }
            if (tasks.isEmpty() && selectedEvents.isEmpty()) item { Text("当天没有安排", modifier = Modifier.padding(24.dp)) }
        }
    }
}
