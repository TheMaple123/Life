package com.example.miuix.todo.feature.home

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.designsystem.TaskRow
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.model.Task
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun HomeScreen(
    repository: TaskRepository,
    tasks: Flow<List<Task>>,
    onOpenTasks: () -> Unit,
    onCreateTask: () -> Unit,
    onEditTask: (String) -> Unit,
    reminderScheduler: ReminderScheduler? = null,
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(30_000)
        }
    }
    val overviewFlow = remember(tasks, now) {
        tasks.map { it.toOverview(now) }.flowOn(Dispatchers.Default)
    }
    val overview by overviewFlow.collectAsStateWithLifecycle(initialValue = null)
    val listsFlow = remember(repository) { repository.observeLists() }
    val lists by listsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val listNames = remember(lists) { lists.associate { it.id to it.name } }
    ReportDrawnWhen { overview != null }
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TodoTopAppBar(title = "首页", scrollBehavior = scrollBehavior) },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateTask) {
                Icon(Icons.Rounded.Add, "新建任务")
            }
        },
    ) { padding ->
        val current = overview
        if (current == null) {
            Text("正在加载任务…", modifier = Modifier.padding(padding).padding(horizontal = 24.dp))
            return@Scaffold
        }
        LazyColumn(
            contentPadding = PaddingValues(bottom = 88.dp),
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                .padding(padding).padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { StatusCard(current, onOpenTasks) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    CountCard("已完成", current.completed, Modifier.weight(1f), onOpenTasks)
                    CountCard("待完成", current.activeCount, Modifier.weight(1f), onOpenTasks)
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("接下来", modifier = Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        TextButton(text = "查看全部", onClick = onOpenTasks)
                    }
                    if (current.upcomingTasks.isEmpty()) {
                        Text(
                            if (current.activeCount > 0) "暂无可做任务，可在待办中查看以后再做" else "暂无待完成任务，点击右下角添加新待办",
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 20.dp),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            fontSize = 14.sp,
                        )
                    } else {
                        current.upcomingTasks.forEach { task ->
                            TaskRow(
                                task = task,
                                listName = listNames[task.listId].orEmpty(),
                                children = current.childrenByParent[task.id].orEmpty(),
                                today = now.toLocalDate(),
                                now = now,
                                onToggle = {
                                    scope.launch {
                                        repository.complete(task.id, true)
                                        reminderScheduler?.cancel(task.id)
                                    }
                                },
                                onClick = { onEditTask(task.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCard(overview: HomeOverview, onClick: () -> Unit) {
    val dark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val urgent = overview.overdue + overview.dueSoon > 0
    val complete = overview.activeCount == 0
    val background = when {
        urgent -> if (dark) Color(0xFF492829) else Color(0xFFFFE4E2)
        complete -> if (dark) Color(0xFF1A3825) else Color(0xFFDFFAE4)
        else -> if (dark) Color(0xFF33373B) else Color(0xFFEAEDF0)
    }
    val accent = when {
        urgent -> if (dark) Color(0xFFFF8A80) else Color(0xFFD84343)
        complete -> if (dark) Color(0xFF70D895) else Color(0xFF35B761)
        else -> if (dark) Color(0xFFADB4BB) else Color(0xFF828B94)
    }
    val title = when {
        urgent && overview.overdue > 0 -> "有任务已逾期"
        urgent -> "有任务即将逾期"
        overview.total == 0 -> "暂无待办"
        complete -> "全部任务已完成"
        else -> "还有任务未完成"
    }
    val subtitle = when {
        urgent && overview.overdue > 0 && overview.dueSoon > 0 -> "${overview.overdue} 项已逾期，${overview.dueSoon} 项即将到期"
        overview.overdue > 0 -> "${overview.overdue} 项任务已超过截止时间"
        overview.dueSoon > 0 -> "${overview.dueSoon} 项任务将在 24 小时内到期"
        overview.total == 0 -> "添加任务，开始安排你的计划"
        complete -> "${overview.completed} 项任务已完成"
        else -> "${overview.activeCount} 项任务等待处理"
    }
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.defaultColors(color = background), onClick = onClick) {
        Box(Modifier.fillMaxWidth().heightIn(min = 148.dp)) {
            Icon(
                imageVector = when {
                    urgent -> Icons.Rounded.ErrorOutline
                    complete -> Icons.Rounded.CheckCircleOutline
                    else -> Icons.AutoMirrored.Rounded.HelpOutline
                },
                contentDescription = null,
                tint = accent,
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = 25.dp, y = if (complete) 28.dp else 21.dp).size(116.dp),
            )
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(title, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, fontSize = 14.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                Spacer(Modifier.height(60.dp))
                Text(
                    text = when {
                        complete -> LocalDateTime.now().format(DateTimeFormatter.ofPattern("M月d日"))
                        else -> "已完成 ${overview.completed} / ${overview.total}"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun CountCard(title: String, count: Int, modifier: Modifier, onClick: () -> Unit) {
    Card(modifier = modifier, onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, fontSize = 15.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            Spacer(Modifier.height(5.dp))
            Text(count.toString(), fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
