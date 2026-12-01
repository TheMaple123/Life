package com.example.miuix.todo.feature.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.designsystem.TaskRow
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.TaskStatus
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.GridView

@Composable
fun TasksScreen(repository: TaskRepository, onCreateTask: () -> Unit, onEditTask: (String) -> Unit, reminderScheduler: ReminderScheduler? = null) {
    var selectedTab by remember { mutableStateOf(0) }
    var search by remember { mutableStateOf("") }
    var searchVisible by remember { mutableStateOf(false) }
    var sidebarVisible by remember { mutableStateOf(false) }
    var selectedListId by remember { mutableStateOf<String?>(null) }
    var selectedTagId by remember { mutableStateOf<String?>(null) }
    val lists by repository.observeLists().collectAsStateWithLifecycle(emptyList())
    val tags by repository.observeTags().collectAsStateWithLifecycle(emptyList())
    LaunchedEffect(lists, selectedListId) {
        if (selectedListId != null && lists.none { it.id == selectedListId }) selectedListId = null
    }
    LaunchedEffect(tags, selectedTagId) {
        if (selectedTagId != null && tags.none { it.id == selectedTagId }) selectedTagId = null
    }
    val query = when (selectedTab) {
        1 -> TaskQuery(listId = selectedListId, tagId = selectedTagId, date = java.time.LocalDate.now(), search = search)
        2 -> TaskQuery(listId = selectedListId, tagId = selectedTagId, status = TaskStatus.COMPLETED, search = search)
        else -> TaskQuery(listId = selectedListId, tagId = selectedTagId, search = search)
    }
    val tasks by repository.observeTasks(query).collectAsStateWithLifecycle(emptyList())
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TodoTopAppBar(
                title = "待办",
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    IconButton(onClick = { sidebarVisible = true }) {
                        Icon(MiuixIcons.GridView, contentDescription = "打开清单与标签")
                    }
                },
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
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(contentPadding = PaddingValues(bottom = 0.dp), modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection).padding(padding).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

            TaskSidebarOverlay(
                visible = sidebarVisible,
                repository = repository,
                lists = lists,
                tags = tags,
                selectedListId = selectedListId,
                selectedTagId = selectedTagId,
                onSelectList = { selectedListId = it },
                onSelectTag = { selectedTagId = it },
                onDismiss = { sidebarVisible = false },
            )
        }
    }
}
