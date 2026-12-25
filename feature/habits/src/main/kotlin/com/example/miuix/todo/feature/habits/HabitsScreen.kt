package com.example.miuix.todo.feature.habits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.domain.HabitRepository
import com.example.miuix.todo.core.domain.isCycleCompleteOn
import com.example.miuix.todo.core.domain.isScheduledOn
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import com.example.miuix.todo.core.model.Habit
import com.example.miuix.todo.core.model.HabitLog
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.LocalDate

@Composable
fun HabitsScreen(
    repository: HabitRepository,
    onHabitReminderChanged: suspend (String) -> Unit,
    onOpenHabit: (String) -> Unit,
) {
    val habits by remember(repository) { repository.observeHabits() }.collectAsStateWithLifecycle(emptyList())
    var showSheet by rememberSaveable { mutableStateOf(false) }
    var retainSheet by remember { mutableStateOf(showSheet) }
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = { TodoTopAppBar(title = "习惯") },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                if (!retainSheet) {
                    retainSheet = true
                    showSheet = true
                }
            }) {
                Icon(MiuixIcons.Add, "新建习惯", tint = MiuixTheme.colorScheme.onPrimary)
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).padding(horizontal = 12.dp),
            contentPadding = PaddingValues(bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(habits, key = { it.id }) { habit ->
                HabitRow(
                    habit = habit,
                    repository = repository,
                    onOpen = { onOpenHabit(habit.id) },
                )
            }
            if (habits.isEmpty()) item {
                Text("还没有习惯", modifier = Modifier.padding(horizontal = 12.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            }
        }
        if (retainSheet) {
            NewHabitSheet(
                show = showSheet,
                onDismiss = { showSheet = false },
                onDismissFinished = { retainSheet = false },
                onSave = { habit ->
                    repository.create(habit)
                    onHabitReminderChanged(habit.id)
                },
            )
        }
    }
}

@Composable
private fun HabitRow(
    habit: Habit,
    repository: HabitRepository,
    onOpen: () -> Unit,
) {
    val logs by remember(repository, habit.id) { repository.observeLogs(habit.id) }.collectAsStateWithLifecycle(emptyList())
    val today = LocalDate.now()
    val count = logs.firstOrNull { it.date == today }?.count ?: 0
    val todayCompleted = count >= habit.dailyGoal
    val scheduled = habit.active && habit.isScheduledOn(today)
    val cycleCompleted = habit.active && habit.isCycleCompleteOn(today)
    val streak = remember(habit, logs, today) { calculateStreak(habit, logs, today) }
    val scope = rememberCoroutineScope()
    var savingProgress by remember { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth(), onClick = onOpen) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    habit.title,
                    modifier = Modifier.weight(1f),
                    style = MiuixTheme.textStyles.title3,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text("$streak 天", style = MiuixTheme.textStyles.title3)
                    Text(
                        "当前连续",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
            TextButton(
                text = when {
                    cycleCompleted -> "本周期已完成"
                    today < habit.startDate -> "尚未开始"
                    todayCompleted -> "已打卡"
                    !scheduled -> "今日休息"
                    habit.dailyGoal == 1 -> "打卡"
                    else -> "打卡 $count/${habit.dailyGoal}"
                },
                enabled = scheduled && !savingProgress,
                onClick = {
                    savingProgress = true
                    val next = if (todayCompleted) 0 else count + 1
                    scope.launch {
                        try {
                            repository.setProgress(habit.id, today, next, next >= habit.dailyGoal)
                        } finally {
                            savingProgress = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

internal fun calculateStreak(habit: Habit, logs: List<HabitLog>, today: LocalDate): Int {
    val completed = logs.asSequence().filter { it.completed }.map { it.date }.toSet()
    if (completed.isEmpty()) return 0
    val earliest = completed.min()
    var cursor = habit.durationDays?.let { minOf(today, habit.startDate.plusDays(it.toLong() - 1)) } ?: today
    if (cursor == today && today !in completed) cursor = cursor.minusDays(1)
    var count = 0
    while (cursor >= earliest && cursor >= habit.startDate) {
        if (habit.isScheduledOn(cursor)) {
            if (cursor !in completed) break
            count++
        }
        cursor = cursor.minusDays(1)
    }
    return count
}
