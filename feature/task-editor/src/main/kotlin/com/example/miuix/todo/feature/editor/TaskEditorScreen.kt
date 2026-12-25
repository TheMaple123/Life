package com.example.miuix.todo.feature.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.domain.ReminderSpec
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.model.INBOX_LIST_ID
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskList
import com.example.miuix.todo.core.model.TaskPriority
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.TaskStatus
import com.example.miuix.todo.core.designsystem.BackNavigationButton
import com.example.miuix.todo.core.designsystem.TaskRow
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet

private val RepeatRules = listOf(null, "DAILY", "WEEKLY")

@Composable
fun NewTaskBottomSheet(
    repository: TaskRepository,
    reminderScheduler: ReminderScheduler,
    initialEpochDay: Long?,
    initialListId: String?,
    initialTagId: String?,
    show: Boolean,
    onDismissRequest: () -> Unit,
    onDismissFinished: () -> Unit,
) {
    TaskEditor(
        repository = repository,
        reminderScheduler = reminderScheduler,
        taskId = null,
        initialEpochDay = initialEpochDay,
        initialListId = initialListId,
        initialTagId = initialTagId,
        onEditSubtask = {},
        onDone = onDismissRequest,
        sheetVisible = show,
        onSheetDismissFinished = onDismissFinished,
    )
}

@Composable
fun TaskEditorScreen(
    repository: TaskRepository,
    reminderScheduler: ReminderScheduler,
    taskId: String?,
    initialEpochDay: Long?,
    initialListId: String? = null,
    initialTagId: String? = null,
    onEditSubtask: (String) -> Unit,
    onDone: () -> Unit,
) {
    TaskEditor(repository, reminderScheduler, taskId, initialEpochDay, initialListId, initialTagId, onEditSubtask, onDone)
}

@Composable
private fun TaskEditor(
    repository: TaskRepository,
    reminderScheduler: ReminderScheduler,
    taskId: String?,
    initialEpochDay: Long?,
    initialListId: String?,
    initialTagId: String?,
    onEditSubtask: (String) -> Unit,
    onDone: () -> Unit,
    sheetVisible: Boolean? = null,
    onSheetDismissFinished: (() -> Unit)? = null,
) {
    val taskFlow = remember(repository, taskId) { taskId?.let(repository::observeTask) ?: flowOf(null) }
    val existing by taskFlow.collectAsStateWithLifecycle(initialValue = null)
    val tagsFlow = remember(repository) { repository.observeTags() }
    val listsFlow = remember(repository) { repository.observeLists() }
    val tags by tagsFlow.collectAsStateWithLifecycle(emptyList())
    val observedLists by listsFlow.collectAsStateWithLifecycle(initialValue = null)
    val lists = observedLists.orEmpty()
    val childTaskFlow = remember(repository, taskId) {
        taskId?.let { repository.observeTasks(TaskQuery(parentId = it, includeCompleted = true, includeArchived = true)) }
            ?: flowOf(emptyList())
    }
    val childTasks by childTaskFlow.collectAsStateWithLifecycle(emptyList())
    var title by rememberSaveable(taskId) { mutableStateOf("") }
    var note by rememberSaveable(taskId) { mutableStateOf("") }
    var dueEpochDay by rememberSaveable(taskId) { mutableStateOf(initialEpochDay) }
    var priorityIndex by rememberSaveable(taskId) { mutableStateOf(0) }
    var repeatIndex by rememberSaveable(taskId) { mutableStateOf(0) }
    var dueSecondOfDay by rememberSaveable(taskId) { mutableStateOf<Int?>(null) }
    var reminderSecondOfDay by rememberSaveable(taskId) { mutableStateOf<Int?>(null) }
    val selectedDate = dueEpochDay?.let(LocalDate::ofEpochDay)
    val selectedTime = dueSecondOfDay?.let { LocalTime.ofSecondOfDay(it.toLong()) }
    val selectedReminderTime = reminderSecondOfDay?.let { LocalTime.ofSecondOfDay(it.toLong()) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var initialized by rememberSaveable(taskId) { mutableStateOf(false) }
    var selectedTagIds by rememberSaveable(
        taskId, initialTagId, stateSaver = listSaver(save = { it.toList() }, restore = { it.toSet() }),
    ) {
        mutableStateOf(setOfNotNull(initialTagId))
    }
    var selectedListId by rememberSaveable(taskId, initialListId) { mutableStateOf(initialListId ?: INBOX_LIST_ID) }
    var subtaskDraft by rememberSaveable(taskId) { mutableStateOf("") }
    var scheduleExpanded by rememberSaveable(taskId) { mutableStateOf(false) }
    var newSubtaskTitles by rememberSaveable(taskId) { mutableStateOf(arrayListOf<String>()) }
    var saving by remember(taskId) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(existing?.id) {
        val task = existing ?: return@LaunchedEffect
        if (initialized) return@LaunchedEffect
        title = task.title
        note = task.note
        dueEpochDay = task.dueDate?.toEpochDay()
        priorityIndex = task.priority.ordinal
        repeatIndex = RepeatRules.indexOf(task.repeatRule).coerceAtLeast(0)
        dueSecondOfDay = task.dueTime?.toLocalTime()?.toSecondOfDay()
        reminderSecondOfDay = task.reminderAt?.toLocalTime()?.toSecondOfDay()
        selectedTagIds = task.tagIds
        selectedListId = task.listId
        initialized = true
    }

    val canSave = title.isNotBlank() && !saving && (taskId == null || initialized)

    fun saveTask() {
        if (title.isBlank() || saving || (taskId != null && !initialized)) return
        val dueTime = selectedTime?.let { selectedDate?.atTime(it) }
        val reminderAt = selectedReminderTime?.let { selectedDate?.atTime(it) }
        val listId = if (observedLists?.none { it.id == selectedListId } == true) INBOX_LIST_ID else selectedListId
        val savedTask = existing ?: Task(listId = listId, title = title.trim())
        val task = savedTask.copy(
            title = title.trim(), note = note.trim(), dueDate = selectedDate,
            priority = TaskPriority.entries[priorityIndex],
            repeatRule = RepeatRules[repeatIndex],
            reminderAt = reminderAt,
            dueTime = dueTime,
            tagIds = selectedTagIds,
        )
        val subtasks = newSubtaskTitles
        saving = true
        scope.launch {
            try {
                if (taskId == null) repository.create(task) else repository.update(task)
                subtasks.forEach { childTitle ->
                    repository.create(Task(listId = task.listId, parentId = task.id, title = childTitle, dueDate = task.dueDate))
                }
                reminderScheduler.cancel(task.id)
                reminderAt?.takeIf { task.status == TaskStatus.ACTIVE }?.let {
                    reminderScheduler.schedule(
                        ReminderSpec(task.id, task.title, it.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                    )
                }
                onDone()
            } finally {
                saving = false
            }
        }
    }
    val latestSave by rememberUpdatedState { saveTask() }

    val form: @Composable (Modifier, PaddingValues) -> Unit = { modifier, padding ->
        LazyColumn(modifier = modifier, contentPadding = padding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                TextField(value = title, onValueChange = { title = it }, label = "任务标题", singleLine = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp))
            }
            item {
                TextField(value = note, onValueChange = { note = it }, label = "备注", modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp))
            }
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    Card {
                        BasicComponent(
                            title = "日期",
                            summary = buildString {
                                append(selectedDate?.let { "${it.year}年${it.monthValue}月${it.dayOfMonth}日" } ?: "未设置日期")
                                selectedTime?.let { append(" · ${it.toString().take(5)}") }
                                selectedReminderTime?.let { append(" · 提醒 ${it.toString().take(5)}") }
                            },
                            endActions = {
                                Icon(
                                    MiuixIcons.ChevronForward,
                                    contentDescription = if (scheduleExpanded) "收起日期选项" else "展开日期选项",
                                    modifier = Modifier.rotate(if (scheduleExpanded) 90f else 0f),
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                )
                            },
                            onClick = { scheduleExpanded = !scheduleExpanded },
                        )
                    }
                    if (scheduleExpanded) {
                        TaskSchedulePicker(
                            date = selectedDate,
                            time = selectedTime,
                            reminderTime = selectedReminderTime,
                            repeatIndex = repeatIndex,
                            onDateChange = { date ->
                                dueEpochDay = date?.toEpochDay()
                                if (date == null) {
                                    dueSecondOfDay = null
                                    reminderSecondOfDay = null
                                }
                            },
                            onTimeChange = { dueSecondOfDay = it?.toSecondOfDay() },
                            onReminderTimeChange = { reminderSecondOfDay = it?.toSecondOfDay() },
                            onRepeatChange = { repeatIndex = it },
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
            item {
                SmallTitle("任务属性")
                Card(modifier = Modifier.padding(horizontal = 12.dp)) {
                    OverlayDropdownPreference(
                        title = "清单",
                        items = lists.map(TaskList::name),
                        selectedIndex = lists.indexOfFirst { it.id == selectedListId }.coerceAtLeast(0),
                        onSelectedIndexChange = { index -> lists.getOrNull(index)?.let { selectedListId = it.id } },
                    )
                    OverlayDropdownPreference(
                        title = "优先级",
                        items = listOf("无", "低", "中", "高"),
                        selectedIndex = priorityIndex,
                        onSelectedIndexChange = { priorityIndex = it },
                    )
                    val keepMultipleTags = selectedTagIds.size > 1
                    val tagOptions = buildList {
                        if (keepMultipleTags) add("保留现有的 ${selectedTagIds.size} 个标签")
                        add("无标签")
                        addAll(tags.map { "#${it.name}" })
                    }
                    val selectedTagIndex = when {
                        keepMultipleTags -> 0
                        selectedTagIds.isEmpty() -> 0
                        else -> tags.indexOfFirst { it.id in selectedTagIds }.let { if (it < 0) 0 else it + 1 }
                    }
                    OverlayDropdownPreference(
                        title = "标签",
                        items = tagOptions,
                        selectedIndex = selectedTagIndex,
                        onSelectedIndexChange = { index ->
                            when {
                                keepMultipleTags && index == 0 -> Unit
                                index == if (keepMultipleTags) 1 else 0 -> selectedTagIds = emptySet()
                                else -> tags.getOrNull(index - if (keepMultipleTags) 2 else 1)?.let { tag -> selectedTagIds = setOf(tag.id) }
                            }
                        },
                    )
                }
            }
            item {
                SmallTitle("子任务")
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    childTasks.forEach { child ->
                        val openChild = { onEditSubtask(child.id) }
                        val toggleChild: () -> Unit = {
                            scope.launch {
                                val completed = child.status == TaskStatus.ACTIVE
                                repository.complete(child.id, completed)
                                if (completed) {
                                    reminderScheduler.cancel(child.id)
                                } else {
                                    child.reminderAt?.takeIf { it.isAfter(LocalDateTime.now()) }?.let {
                                        reminderScheduler.schedule(
                                            ReminderSpec(child.id, child.title, it.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                                        )
                                    }
                                }
                            }
                        }
                        TaskRow(
                            title = child.title,
                            status = child.status,
                            priority = child.priority,
                            dueText = child.dueDate?.toString(),
                            onToggle = toggleChild,
                            onClick = openChild,
                        )
                    }
                    newSubtaskTitles.forEach { child ->
                        TaskRow(
                            title = child, status = TaskStatus.ACTIVE, priority = TaskPriority.NONE, dueText = selectedDate?.toString(),
                            onToggle = {}, onClick = {},
                        )
                    }
                    Card {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            TextField(value = subtaskDraft, onValueChange = { subtaskDraft = it }, label = "添加子任务", singleLine = true, modifier = Modifier.weight(1f))
                            TextButton(
                                text = "添加",
                                onClick = {
                                    if (subtaskDraft.isNotBlank()) {
                                        newSubtaskTitles = ArrayList(newSubtaskTitles + subtaskDraft.trim())
                                        subtaskDraft = ""
                                    }
                                },
                            )
                        }
                    }
                }
            }
            if (sheetVisible == null) item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    val loadedTask = existing
                    if (loadedTask != null && loadedTask.status != TaskStatus.ARCHIVED) {
                        TextButton(
                            text = "放弃",
                            onClick = {
                                scope.launch {
                                    repository.archive(loadedTask.id)
                                    reminderScheduler.cancel(loadedTask.id)
                                    childTasks.forEach { reminderScheduler.cancel(it.id) }
                                    onDone()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (loadedTask != null) {
                        TextButton(
                            text = "删除",
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    TextButton(text = "取消", onClick = onDone, modifier = Modifier.weight(1f))
                    TextButton(
                        text = "保存",
                        enabled = canSave,
                        onClick = { latestSave() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    }
    if (sheetVisible != null) {
        OverlayBottomSheet(
            show = sheetVisible,
            title = "新建任务",
            startAction = {
                IconButton(onClick = onDone, enabled = !saving && sheetVisible, minWidth = 48.dp, minHeight = 48.dp) {
                    Icon(MiuixIcons.Close, contentDescription = "取消")
                }
            },
            endAction = {
                val enabled = canSave && sheetVisible
                val colors = MiuixTheme.colorScheme
                IconButton(onClick = { latestSave() }, enabled = enabled, minWidth = 48.dp, minHeight = 48.dp) {
                    Icon(MiuixIcons.Ok, contentDescription = "保存", tint = if (enabled) colors.primary else colors.disabledOnSurface)
                }
            },
            allowDismiss = !saving,
            onDismissRequest = onDone,
            onDismissFinished = onSheetDismissFinished,
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().navigationBarsPadding()) {
                form(Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.88f), PaddingValues(vertical = 12.dp))
            }
        }
    } else {
        Scaffold(
            topBar = {
                TodoTopAppBar(
                    title = if (taskId == null) "新建任务" else "编辑任务",
                    navigationIcon = { BackNavigationButton(onDone) },
                )
            },
        ) { padding -> form(Modifier, padding) }
    }
    if (showDeleteDialog && existing != null) {
        Dialog(onDismissRequest = { showDeleteDialog = false }) {
            Card(modifier = Modifier.padding(24.dp)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("删除任务？")
                    Text("任务及其子任务会被永久删除。")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(text = "取消", onClick = { showDeleteDialog = false }, modifier = Modifier.weight(1f))
                        TextButton(text = "删除", onClick = {
                            scope.launch {
                                repository.delete(existing!!.id)
                                reminderScheduler.cancel(existing!!.id)
                                childTasks.forEach { reminderScheduler.cancel(it.id) }
                                showDeleteDialog = false
                                onDone()
                            }
                        }, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                    }
                }
            }
        }
    }
}
