package com.example.miuix.todo.feature.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.domain.TaskStatsUseCase
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.designsystem.BackNavigationButton
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun StatsScreen(repository: TaskRepository, onBack: () -> Unit) {
    val report = TaskStatsUseCase(repository)().collectAsStateWithLifecycle(null).value
    Scaffold(
        topBar = {
            TodoTopAppBar(
                title = "统计报表",
                navigationIcon = { BackNavigationButton(onBack) },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MetricCard("今日完成", "${report?.completedToday ?: 0}", Modifier.weight(1f))
                MetricCard("今日任务", "${report?.totalToday ?: 0}", Modifier.weight(1f))
                MetricCard("逾期", "${report?.overdue ?: 0}", Modifier.weight(1f))
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallTitle("完成率")
                    val ratio = report?.completionRate ?: 0f
                    Text("${(ratio * 100).toInt()}%")
                    Box(modifier = Modifier.fillMaxWidth().height(8.dp).background(MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.18f))) {
                        Box(modifier = Modifier.fillMaxWidth(ratio.coerceIn(0f, 1f)).height(8.dp).background(MiuixTheme.colorScheme.primary))
                    }
                }
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SmallTitle("最近 7 天")
                    Row(modifier = Modifier.fillMaxWidth().height(140.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val values = report?.dailyCompleted.orEmpty()
                        val max = values.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                        values.forEach { (date, count) ->
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Bottom) {
                                Box(modifier = Modifier.fillMaxWidth().height((100 * count.toFloat() / max).dp).background(MiuixTheme.colorScheme.primary))
                                Text(date.dayOfMonth.toString(), modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, modifier: Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title)
            Text(value)
        }
    }
}
