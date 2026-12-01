package com.example.miuix.todo.feature.home

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.designsystem.SectionTitle
import com.example.miuix.todo.core.designsystem.SummaryCard
import com.example.miuix.todo.core.designsystem.TaskRow
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import com.example.miuix.todo.core.domain.OccurrenceCalculator
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskStatus
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.runtime.rememberCoroutineScope
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    repository: TaskRepository,
    tasks: Flow<List<Task>>,
    onOpenTasks: () -> Unit,
    onCreateTask: () -> Unit,
    onEditTask: (String) -> Unit,
    reminderScheduler: ReminderScheduler? = null,
) {
    val today = LocalDate.now()
    val overviewFlow = remember(tasks, today) {
        tasks.map { it.toOverview(today) }.flowOn(Dispatchers.Default)
    }
    val overview by overviewFlow.collectAsStateWithLifecycle(initialValue = null)
    ReportDrawnWhen { overview != null }
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TodoTopAppBar(title = "今日概览", scrollBehavior = scrollBehavior) },
        floatingActionButton = { FloatingActionButton(onClick = onCreateTask) { Icon(Icons.Rounded.Add, "新建任务") } },
    ) { padding ->
        val current = overview
        LazyColumn(contentPadding = PaddingValues(bottom = 0.dp), modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection).padding(padding).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    SummaryCard("今日完成", current?.let { "${it.completed}/${it.todayCount}" } ?: "—", "完成进度", Modifier.weight(1f))
                    SummaryCard("待处理", current?.activeCount?.toString() ?: "—", "全部任务", Modifier.weight(1f))
                }
            }
            if (current == null) {
                item { SectionTitle("正在加载任务…") }
                return@LazyColumn
            }
            if (current.overdue > 0) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), onClick = onOpenTasks) {
                        Text("有 ${current.overdue} 项任务已逾期", modifier = Modifier.padding(16.dp))
                    }
                }
            }
            item { SectionTitle("今天") }
            items(current.todayTasks, key = { "today-${it.id}" }) { task ->
                TaskRow(task.title, task.status == TaskStatus.COMPLETED, task.priority, task.dueDate?.toString(), onToggle = { scope.launch { val completing = task.status != TaskStatus.COMPLETED; repository.complete(task.id, completing); if (completing) reminderScheduler?.cancel(task.id) } }, onClick = { onEditTask(task.id) })
            }
            item { SectionTitle("即将到期") }
            items(current.upcomingTasks, key = { "upcoming-${it.id}" }) { task ->
                TaskRow(task.title, false, task.priority, task.dueDate?.toString(), onToggle = { scope.launch { repository.complete(task.id, true); reminderScheduler?.cancel(task.id) } }, onClick = { onEditTask(task.id) })
            }
        }
    }
}

private data class HomeOverview(
    val todayCount: Int,
    val completed: Int,
    val activeCount: Int,
    val overdue: Int,
    val todayTasks: List<Task>,
    val upcomingTasks: List<Task>,
)

private fun List<Task>.toOverview(today: LocalDate): HomeOverview {
    val todayTasks = ArrayList<Task>(5)
    val upcomingTasks = ArrayList<Task>(4)
    var todayCount = 0
    var completed = 0
    var activeCount = 0
    var overdue = 0
    for (task in this) {
        if (OccurrenceCalculator.occursOn(task, today)) {
            todayCount++
            if (task.status == TaskStatus.COMPLETED) completed++
            if (todayTasks.size < 5) todayTasks += task
        }
        if (task.status == TaskStatus.ACTIVE) {
            activeCount++
            if (task.dueDate?.isBefore(today) == true) overdue++
            if (upcomingTasks.size < 4) upcomingTasks += task
        }
    }
    return HomeOverview(todayCount, completed, activeCount, overdue, todayTasks, upcomingTasks)
}
