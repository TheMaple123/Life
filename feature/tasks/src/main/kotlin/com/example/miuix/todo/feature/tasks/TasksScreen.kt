package com.example.miuix.todo.feature.tasks

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.designsystem.TaskRow
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.domain.ReminderSpec
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.model.INBOX_LIST_ID
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.TaskMode
import com.example.miuix.todo.core.model.TaskStatus
import com.example.miuix.todo.core.navigation.TodoRoute
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.Close
import top.yukonga.miuix.kmp.icon.basic.Search
import top.yukonga.miuix.kmp.icon.basic.Sidebar
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.ExpandLess
import top.yukonga.miuix.kmp.icon.extended.ExpandMore
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val TaskPlacementDurationMillis = 220
private val TaskPlacementSpec = tween<IntOffset>(TaskPlacementDurationMillis, easing = FastOutSlowInEasing)

private class TaskCompletion {
    val titleProgress = Animatable(0f)
    var keepInMain by mutableStateOf(true)
}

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
    var finishedExpanded by rememberSaveable { mutableStateOf(true) }
    val listFlow = remember(repository) { repository.observeLists() }
    val tagFlow = remember(repository) { repository.observeTags() }
    val tasksFlow = remember(repository) {
        repository.observeTasks(TaskQuery(includeCompleted = true, includeArchived = true))
    }
    val observedLists by listFlow.collectAsStateWithLifecycle(initialValue = null)
    val observedTags by tagFlow.collectAsStateWithLifecycle(initialValue = null)
    val allTasks by tasksFlow.collectAsStateWithLifecycle(initialValue = null)
    val completing = remember(repository) { mutableStateMapOf<String, TaskCompletion>() }
    val completionSnapshot = completing.toMap()
    val completingInMain = if (completionSnapshot.isEmpty()) emptySet() else {
        completionSnapshot.filterValues { it.keepInMain }.keys
    }
    val lists = observedLists.orEmpty()
    val tags = observedTags.orEmpty()
    val listNames = remember(observedLists) { observedLists.orEmpty().associate { it.id to it.name } }
    val childrenByParent = remember(allTasks) { allTasks.orEmpty().filter { it.parentId != null }.groupBy { it.parentId } }
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(30_000)
        }
    }
    val today = now.toLocalDate()
    val sections = remember(allTasks, today, completingInMain) {
        val tasks = allTasks.orEmpty()
        // Save immediately, but keep the row in place until its feedback has played.
        val displayed = if (completingInMain.isEmpty()) tasks else tasks.map { task ->
            if (task.status == TaskStatus.COMPLETED && task.id in completingInMain) {
                task.copy(status = TaskStatus.ACTIVE)
            } else {
                task
            }
        }
        TaskSections(displayed, today)
    }
    val reminders = remember(sections, now) { sections.upcomingReminders(now) }
    val query = search.trim()
    val taskGroups = remember(sections, view, categoryId, query, reminders) {
        sections.groupsFor(view, categoryId, query, reminders)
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
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var scaffoldCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var searchBounds by remember { mutableStateOf<Rect?>(null) }
    var searchButtonBounds by remember { mutableStateOf<Rect?>(null) }

    fun closeSearch() {
        searchVisible = false
        search = ""
        focusManager.clearFocus()
        keyboard?.hide()
    }

    fun completeTask(task: Task) {
        if (task.id in completing) return
        val completion = TaskCompletion()
        completing[task.id] = completion
        scope.launch {
            try {
                coroutineScope {
                    launch {
                        repository.complete(task.id, completed = true)
                        reminderScheduler?.cancel(task.id)
                    }
                    completion.titleProgress.animateTo(1f, tween(380, easing = LinearEasing))
                }
                snapshotFlow { allTasks?.find { it.id == task.id }?.status }
                    .first { it != TaskStatus.ACTIVE }
                val firstVisibleIndex = listState.firstVisibleItemIndex
                if (listState.layoutInfo.visibleItemsInfo.any { it.index == firstVisibleIndex && it.key == task.id }) {
                    // Stay at this scroll position instead of following the row into the finished group.
                    listState.requestScrollToItem(firstVisibleIndex, listState.firstVisibleItemScrollOffset)
                }
                completion.keepInMain = false
                // Give the list a frame to start moving the row before timing its travel.
                withFrameNanos {}
                animate(0f, 1f, animationSpec = tween(TaskPlacementDurationMillis)) { _, _ -> }
            } finally {
                completing.remove(task.id)
            }
        }
    }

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
                initialMode = when (view) {
                    TaskView.LATER -> TaskMode.LATER
                    TaskView.RECORD -> TaskMode.RECORD
                    else -> TaskMode.NORMAL
                },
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
        modifier = Modifier.fillMaxSize()
            .onGloballyPositioned { scaffoldCoordinates = it }
            .pointerInput(searchVisible) {
                if (searchVisible) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        var moved = false
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) moved = true
                        } while (event.changes.any { it.pressed })
                        val rootPosition = scaffoldCoordinates?.takeIf { it.isAttached }?.localToRoot(down.position)
                        if (!moved && rootPosition != null && searchBounds?.contains(rootPosition) != true &&
                            searchButtonBounds?.contains(rootPosition) != true) closeSearch()
                    }
                }
            },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TodoTopAppBar(
                title = title,
                scrollBehavior = scrollBehavior,
                startsWithSectionTitle = !searchVisible && taskGroups.main.isEmpty() && taskGroups.finished.isNotEmpty(),
                navigationIcon = {
                    IconButton(onClick = { sidebarVisible = true }) {
                        Icon(MiuixIcons.Basic.Sidebar, contentDescription = "打开待办侧栏")
                    }
                },
                actions = {
                    IconButton(modifier = Modifier.onGloballyPositioned { searchButtonBounds = it.boundsInRoot() }, onClick = {
                        if (searchVisible) closeSearch() else searchVisible = true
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
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).onGloballyPositioned { searchBounds = it.boundsInRoot() }.focusRequester(searchFocus),
                    )
                }
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = 88.dp),
                    modifier = Modifier.weight(1f).nestedScroll(scrollBehavior.nestedScrollConnection),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val taskRow: @Composable (Task, Modifier) -> Unit = { task, modifier ->
                        val isActive = task.status == TaskStatus.ACTIVE
                        val completion = completionSnapshot[task.id]
                        TaskRow(
                            task = if (completion?.keepInMain == true) task.copy(status = TaskStatus.COMPLETED) else task,
                            listName = listNames[task.listId].orEmpty(),
                            children = childrenByParent[task.id].orEmpty(),
                            today = today,
                            now = now,
                            onRestore = { scope.launch { repository.update(task.copy(mode = TaskMode.NORMAL, availableDate = null)) } },
                            onToggle = toggle@{
                                if (task.id in completing) return@toggle
                                if (isActive) {
                                    completeTask(task)
                                } else {
                                    scope.launch {
                                        repository.complete(task.id, completed = false)
                                        task.reminderAt?.takeIf { it.isAfter(LocalDateTime.now()) }?.let {
                                            reminderScheduler?.schedule(
                                                ReminderSpec(task.id, task.title, it.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()),
                                            )
                                        }
                                    }
                                }
                            },
                            onClick = { onEditTask(task.id) },
                            modifier = modifier,
                            completionProgress = completion?.titleProgress?.asState(),
                            accentCompletedCheckbox = completion != null,
                        )
                    }
                    items(taskGroups.main, key = { it.id }) {
                        taskRow(it, Modifier.animateItem(placementSpec = TaskPlacementSpec))
                    }
                    if (taskGroups.finished.isNotEmpty()) {
                        item(key = "finished-tasks-heading") {
                            FinishedTasksTitle(
                                expanded = finishedExpanded,
                                firstItem = taskGroups.main.isEmpty(),
                                onToggle = { finishedExpanded = !finishedExpanded },
                                modifier = Modifier.animateItem(placementSpec = TaskPlacementSpec),
                            )
                        }
                        if (finishedExpanded) {
                            items(taskGroups.finished, key = { it.id }) {
                                taskRow(it, Modifier.animateItem(placementSpec = TaskPlacementSpec))
                            }
                        }
                    }
                    if (allTasks != null && taskGroups.main.isEmpty() && taskGroups.finished.isEmpty()) {
                        item {
                            Text(
                                text = when {
                                    query.isNotEmpty() -> "没有找到匹配的任务"
                                    view == TaskView.REMINDERS -> "没有即将到来的任务提醒"
                                    view == TaskView.LATER -> "没有以后再做的任务"
                                    view == TaskView.RECORD -> "还没有记录"
                                    view == TaskView.ARCHIVED -> "没有已放弃的任务"
                                    else -> "暂时没有任务"
                                },
                                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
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
                    when (type) {
                        TaskView.REMINDERS -> reminders.size
                        TaskView.RECORD -> sections.tasksFor(type, id).size
                        else -> sections.tasksFor(type, id).count { !it.isRecord }
                    }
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

@Composable
private fun FinishedTasksTitle(
    expanded: Boolean,
    firstItem: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val toggleLabel = if (expanded) "收起已完成和已放弃的任务" else "展开已完成和已放弃的任务"
    Row(
        modifier = modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = toggleLabel, onClick = onToggle)
            .semantics {
                heading()
                stateDescription = if (expanded) "已展开" else "已收起"
            }
            .padding(start = 12.dp, end = 12.dp, top = if (firstItem) 8.dp else 3.5.dp, bottom = 3.5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SmallTitle("已完成&已放弃", modifier = Modifier.weight(1f), insideMargin = PaddingValues(0.dp))
        Icon(
            imageVector = if (expanded) MiuixIcons.ExpandLess else MiuixIcons.ExpandMore,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onBackgroundVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}
