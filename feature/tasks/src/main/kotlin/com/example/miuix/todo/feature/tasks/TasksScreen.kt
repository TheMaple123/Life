package com.example.miuix.todo.feature.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.designsystem.TaskRow
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.TaskStatus
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search

@Composable
fun TasksScreen(repository: TaskRepository, onCreateTask: () -> Unit, onEditTask: (String) -> Unit, reminderScheduler: ReminderScheduler? = null) {
    var selectedTab by remember { mutableStateOf(0) }
    var search by remember { mutableStateOf("") }
    var searchVisible by remember { mutableStateOf(false) }
    var selectedListIndex by remember { mutableStateOf(0) }
    var selectedTagIndex by remember { mutableStateOf(0) }
    val lists by repository.observeLists().collectAsStateWithLifecycle(emptyList())
    val tags by repository.observeTags().collectAsStateWithLifecycle(emptyList())
    val selectedListId = lists.getOrNull(selectedListIndex - 1)?.id
    val selectedTagId = tags.getOrNull(selectedTagIndex - 1)?.id
    val query = when (selectedTab) {
        1 -> TaskQuery(listId = selectedListId, tagId = selectedTagId, date = java.time.LocalDate.now(), search = search)
        2 -> TaskQuery(listId = selectedListId, tagId = selectedTagId, status = TaskStatus.COMPLETED, search = search)
        else -> TaskQuery(listId = selectedListId, tagId = selectedTagId, search = search)
    }
    val tasks by repository.observeTasks(query).collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    Scaffold(
        topBar = {
            TopAppBar(
                title = "待办",
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) search = ""
                    }) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = if (searchVisible) "关闭搜索" else "搜索任务",
                        )
                    }
                },
            )
        },
        floatingActionButton = { FloatingActionButton(onClick = onCreateTask) { Icon(Icons.Rounded.Add, "新建任务") } },
    ) { padding ->
        LazyColumn(contentPadding = PaddingValues(bottom = 96.dp), modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection).padding(padding).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                TabRow(tabs = listOf("全部", "今天", "已完成"), selectedTabIndex = selectedTab, onTabSelected = { selectedTab = it }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp))
            }
            if (searchVisible) {
                item {
                    TextField(
                        value = search,
                        onValueChange = { search = it },
                        label = "搜索任务",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    OverlayDropdownPreference(
                        title = "清单",
                        items = listOf("全部清单") + lists.map { it.name },
                        selectedIndex = selectedListIndex.coerceAtMost(lists.size),
                        onSelectedIndexChange = { selectedListIndex = it },
                    )
                    OverlayDropdownPreference(
                        title = "标签",
                        items = listOf("全部标签") + tags.map { "#${it.name}" },
                        selectedIndex = selectedTagIndex.coerceAtMost(tags.size),
                        onSelectedIndexChange = { selectedTagIndex = it },
                    )
                }
            }
            items(tasks, key = { it.id }) { task ->
                TaskRow(
                    title = task.title,
                    completed = task.status == TaskStatus.COMPLETED,
                    priority = task.priority,
                    dueText = task.dueDate?.toString(),
                    onToggle = { scope.launch { val completing = task.status != TaskStatus.COMPLETED; repository.complete(task.id, completing); if (completing) reminderScheduler?.cancel(task.id) } },
                    onClick = { onEditTask(task.id) },
                )
            }
            if (tasks.isEmpty()) item { Text("暂时没有任务", modifier = Modifier.padding(24.dp)) }
        }
    }
}
