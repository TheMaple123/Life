package com.example.miuix.todo.feature.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.designsystem.TaskRow
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.domain.ReminderSpec
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.model.INBOX_LIST_ID
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.TaskStatus
import com.example.miuix.todo.core.navigation.TodoRoute
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.Close
import top.yukonga.miuix.kmp.icon.basic.Search
import top.yukonga.miuix.kmp.icon.basic.Sidebar
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val ReminderDateTimeFormat = DateTimeFormatter.ofPattern("M月d日 HH:mm")

@Composable
fun TasksScreen(
    repository: TaskRepository,
    onCreateTask: (TodoRoute.EditTask) -> Unit,
    onEditTask: (String) -> Unit,
    onOpenSettings: () -> Unit,
    reminderScheduler: ReminderScheduler? = null,
) {
    var view by rememberSaveable { mutableStateOf(TaskView.ALL) }
    var categoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var search by rememberSaveable { mutableStateOf("") }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var sidebarVisible by rememberSaveable { mutableStateOf(false) }
    val listFlow = remember(repository) { repository.observeLists() }
    val tagFlow = remember(repository) { repository.observeTags() }
    val tasksFlow = remember(repository) {
        repository.observeTasks(TaskQuery(includeCompleted = true, includeArchived = true))
    }
    val observedLists by listFlow.collectAsStateWithLifecycle(initialValue = null)
    val observedTags by tagFlow.collectAsStateWithLifecycle(initialValue = null)
    val allTasks by tasksFlow.collectAsStateWithLifecycle(initialValue = null)
    val lists = observedLists.orEmpty()
    val tags = observedTags.orEmpty()
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(30_000)
        }
    }
    val today = now.toLocalDate()
    val sections = remember(allTasks, today) { TaskSections(allTasks.orEmpty(), today) }
    val reminders = remember(sections, now) { sections.upcomingReminders(now) }
    val viewTasks = if (view == TaskView.REMINDERS) reminders else sections.tasksFor(view, categoryId)
    val query = search.trim()
    val tasks = remember(viewTasks, view, query, allTasks) {
        if (query.isEmpty()) viewTasks else {
            val candidates = if (view == TaskView.ALL) {
                allTasks.orEmpty().filter { it.status != TaskStatus.ARCHIVED }
            } else viewTasks
            candidates.filter { it.title.contains(query, ignoreCase = true) || it.note.contains(query, ignoreCase = true) }
        }
    }
    val title = when (view) {
        TaskView.LIST -> lists.find { it.id == categoryId }?.name ?: view.title
        TaskView.TAG -> tags.find { it.id == categoryId }?.name ?: view.title
        TaskView.ALL -> "待办"
        else -> view.title
    }
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    val searchFocus = remember { FocusRequester() }

    fun selectView(nextView: TaskView, id: String? = null) {
        view = nextView
        categoryId = id
        searchVisible = false
        search = ""
        sidebarVisible = false
    }

    fun createTask() {
        onCreateTask(
            TodoRoute.EditTask(
                epochDay = today.toEpochDay().takeIf { view == TaskView.TODAY || view == TaskView.NEXT_SEVEN_DAYS },
                listId = when (view) {
                    TaskView.INBOX -> INBOX_LIST_ID
                    TaskView.LIST -> categoryId
                    else -> null
                },
                tagId = categoryId.takeIf { view == TaskView.TAG },
            ),
        )
    }

    LaunchedEffect(observedLists, observedTags, view, categoryId) {
        val missing = when (view) {
            TaskView.LIST -> observedLists?.none { it.id == categoryId }
            TaskView.TAG -> observedTags?.none { it.id == categoryId }
            else -> false
        }
        if (missing == true) {
            view = TaskView.ALL
            categoryId = null
        }
    }
    LaunchedEffect(view, categoryId, query) { listState.scrollToItem(0) }
    LaunchedEffect(searchVisible) { if (searchVisible) searchFocus.requestFocus() }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TodoTopAppBar(
                title = title,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    IconButton(onClick = { sidebarVisible = true }) {
                        Icon(MiuixIcons.Basic.Sidebar, contentDescription = "打开待办侧栏")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        searchVisible = !searchVisible
                        if (!searchVisible) search = ""
                    }) {
                        Icon(
                            imageVector = if (searchVisible) MiuixIcons.Basic.Close else MiuixIcons.Basic.Search,
                            contentDescription = if (searchVisible) "关闭搜索" else "搜索任务",
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            if (view != TaskView.ARCHIVED && view != TaskView.COMPLETED && view != TaskView.REMINDERS) {
                FloatingActionButton(onClick = ::createTask) {
                    Icon(MiuixIcons.Add, "新建任务", tint = MiuixTheme.colorScheme.onPrimary)
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp)) {
                if (searchVisible) {
                    TextField(
                        value = search,
                        onValueChange = { search = it },
                        label = "搜索任务标题或备注",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).focusRequester(searchFocus),
                    )
                }
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(top = 4.dp, bottom = 88.dp),
                    modifier = Modifier.weight(1f).nestedScroll(scrollBehavior.nestedScrollConnection),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(tasks, key = { it.id }) { task ->
                        fun activateTask() {
                            scope.launch {
                                repository.complete(task.id, completed = false)
                                task.reminderAt?.takeIf { it.isAfter(LocalDateTime.now()) }?.let {
                                    reminderScheduler?.schedule(
                                        ReminderSpec(task.id, task.title, it.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()),
                                    )
                                }
                            }
                        }
                        if (task.status == TaskStatus.ARCHIVED) {
                            Card {
                                BasicComponent(
                                    title = task.title,
                                    summary = task.dueDate?.toString() ?: "无截止日期",
                                    onClick = { onEditTask(task.id) },
                                    endActions = { TextButton("恢复", onClick = ::activateTask) },
                                )
                            }
                        } else {
                            TaskRow(
                                title = task.title,
                                completed = task.status == TaskStatus.COMPLETED,
                                priority = task.priority,
                                dueText = if (view == TaskView.REMINDERS) {
                                    task.reminderAt?.format(ReminderDateTimeFormat)
                                } else {
                                    task.dueDate?.toString()
                                },
                                onToggle = {
                                    if (task.status == TaskStatus.COMPLETED) activateTask()
                                    else scope.launch {
                                        repository.complete(task.id, completed = true)
                                        reminderScheduler?.cancel(task.id)
                                    }
                                },
                                onClick = { onEditTask(task.id) },
                            )
                        }
                    }
                    if (allTasks != null && tasks.isEmpty()) {
                        item {
                            Text(
                                text = when {
                                    query.isNotEmpty() -> "没有找到匹配的任务"
                                    view == TaskView.REMINDERS -> "没有即将到来的任务提醒"
                                    view == TaskView.ARCHIVED -> "没有已放弃的任务"
                                    else -> "暂时没有任务"
                                },
                                modifier = Modifier.padding(24.dp),
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        }
                    }
                }
            }

            TaskSidebarOverlay(
                visible = sidebarVisible,
                repository = repository,
                lists = lists,
                tags = tags,
                view = view,
                categoryId = categoryId,
                taskCount = { type, id ->
                    if (type == TaskView.REMINDERS) reminders.size else sections.tasksFor(type, id).size
                },
                onSelect = ::selectView,
                onSearch = {
                    selectView(TaskView.ALL)
                    searchVisible = true
                },
                onOpenSettings = {
                    sidebarVisible = false
                    onOpenSettings()
                },
                onDismiss = { sidebarVisible = false },
            )
        }
    }
}
