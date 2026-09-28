package com.example.miuix.todo.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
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
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.TaskStatus
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    repository: TaskRepository,
    onOpenTasks: () -> Unit,
    onCreateTask: () -> Unit,
    onEditTask: (String) -> Unit,
    reminderScheduler: ReminderScheduler? = null,
) {
    val today = remember { java.time.LocalDate.now() }
    val tasks by repository.observeTasks(TaskQuery(date = today, includeCompleted = true)).collectAsStateWithLifecycle(emptyList())
    val upcoming by repository.observeTasks(TaskQuery(includeCompleted = false)).collectAsStateWithLifecycle(emptyList())
    val completed = tasks.count { it.status == TaskStatus.COMPLETED }
    val overdue = upcoming.count { it.dueDate?.isBefore(today) == true }
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()

    Scaffold(
        topBar = { TopAppBar(title = "今日概览", scrollBehavior = scrollBehavior) },
        floatingActionButton = { FloatingActionButton(onClick = onCreateTask) { Icon(Icons.Rounded.Add, "新建任务") } },
    ) { padding ->
        LazyColumn(contentPadding = PaddingValues(bottom = 96.dp), modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection).padding(padding).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    SummaryCard("今日完成", "$completed/${tasks.size}", "完成进度", Modifier.weight(1f))
                    SummaryCard("待处理", upcoming.size.toString(), "全部任务", Modifier.weight(1f))
                }
            }
            if (overdue > 0) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), onClick = onOpenTasks) {
                        Text("有 $overdue 项任务已逾期", modifier = Modifier.padding(16.dp))
                    }
                }
            }
            item { SectionTitle("今天") }
            items(tasks.take(5), key = { "today-${it.id}" }) { task ->
                TaskRow(task.title, task.status == TaskStatus.COMPLETED, task.priority, task.dueDate?.toString(), onToggle = { scope.launch { val completing = task.status != TaskStatus.COMPLETED; repository.complete(task.id, completing); if (completing) reminderScheduler?.cancel(task.id) } }, onClick = { onEditTask(task.id) })
            }
            item { SectionTitle("即将到期") }
            items(upcoming.take(4), key = { "upcoming-${it.id}" }) { task ->
                TaskRow(task.title, false, task.priority, task.dueDate?.toString(), onToggle = { scope.launch { repository.complete(task.id, true); reminderScheduler?.cancel(task.id) } }, onClick = { onEditTask(task.id) })
            }
        }
    }
}
