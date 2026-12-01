package com.example.miuix.todo.feature.habits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.domain.HabitRepository
import com.example.miuix.todo.core.designsystem.BackNavigationButton
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import com.example.miuix.todo.core.model.Habit
import com.example.miuix.todo.core.model.HabitLog
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import java.time.LocalDate

@Composable
fun HabitsScreen(repository: HabitRepository, onBack: () -> Unit) {
    val habits by repository.observeHabits().collectAsStateWithLifecycle(emptyList())
    var draft by rememberSaveable { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    Scaffold(
        topBar = {
            TodoTopAppBar(
                title = "习惯",
                navigationIcon = { BackNavigationButton(onBack) },
            )
        },
    ) { padding ->
        LazyColumn(modifier = Modifier.padding(padding).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    TextField(draft, { draft = it }, label = "新习惯", singleLine = true, modifier = Modifier.weight(1f))
                    TextButton("添加", onClick = {
                        if (draft.isNotBlank()) {
                            scope.launch { repository.create(Habit(title = draft.trim())) }
                            draft = ""
                        }
                    })
                }
            }
            items(habits, key = { it.id }) { habit -> HabitRow(habit, repository) }
            if (habits.isEmpty()) item { Text("还没有习惯", modifier = Modifier.padding(24.dp)) }
        }
    }
}

@Composable
private fun HabitRow(habit: Habit, repository: HabitRepository) {
    val logs by repository.observeLogs(habit.id).collectAsStateWithLifecycle(emptyList())
    val today = LocalDate.now()
    val todayCompleted = logs.any { it.date == today && it.completed }
    val streak = remember(logs) { calculateStreak(logs, today) }
    val scope = rememberCoroutineScope()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(habit.title)
            Text("连续 $streak 天 · 本周 ${logs.count { it.date >= today.minusDays(6) && it.completed }}/7")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                TextButton(if (todayCompleted) "已打卡" else "今日打卡", onClick = { scope.launch { repository.toggle(habit.id, today, !todayCompleted) } }, modifier = Modifier.weight(1f))
                TextButton("删除", onClick = { scope.launch { repository.delete(habit.id) } }, modifier = Modifier.weight(1f))
            }
        }
    }
}

private fun calculateStreak(logs: List<HabitLog>, today: LocalDate): Int {
    val completed = logs.asSequence().filter { it.completed }.map { it.date }.toSet()
    var cursor = today
    var count = 0
    while (cursor in completed) { count++; cursor = cursor.minusDays(1) }
    return count
}
