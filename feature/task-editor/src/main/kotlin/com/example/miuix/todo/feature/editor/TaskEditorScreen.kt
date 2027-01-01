package com.example.miuix.todo.feature.editor

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.domain.ReminderSpec
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.model.INBOX_LIST_ID
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskMode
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
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.menu.OverlayIconDropdownMenu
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
import top.yukonga.miuix.kmp.window.WindowDialog

private val RepeatRules = listOf(null, "DAILY", "WEEKLY")

private fun LocalDate.displayDate(): String = "${year}年${monthValue}月${dayOfMonth}日"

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
    initialMode: TaskMode = TaskMode.NORMAL,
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
        initialMode = initialMode,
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
    initialMode: TaskMode = TaskMode.NORMAL,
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
    var modeIndex by rememberSaveable(taskId, initialMode) { mutableStateOf(initialMode.ordinal) }
    var availableEpochDay by rememberSaveable(taskId) { mutableStateOf<Long?>(null) }
    var countdown by rememberSaveable(taskId) { mutableStateOf(false) }
    var reminderEpochDay by rememberSaveable(taskId) { mutableStateOf<Long?>(null) }
    var showReminderDialog by rememberSaveable(taskId) { mutableStateOf(false) }
    var showAvailableDialog by rememberSaveable(taskId) { mutableStateOf(false) }
    var reminderSecondOfDay by rememberSaveable(taskId) { mutableStateOf<Int?>(null) }
    val selectedDate = dueEpochDay?.let(LocalDate::ofEpochDay)
    val selectedTime = dueSecondOfDay?.let { LocalTime.ofSecondOfDay(it.toLong()) }
    val selectedReminderTime = reminderSecondOfDay?.let { LocalTime.ofSecondOfDay(it.toLong()) }
    var dateConflict by rememberSaveable(taskId) { mutableStateOf(false) }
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
    var showScheduleDialog by rememberSaveable(taskId) { mutableStateOf(false) }
    var newSubtaskTitles by rememberSaveable(taskId) { mutableStateOf(arrayListOf<String>()) }
    var saving by remember(taskId) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    var leaving by remember(taskId) { mutableStateOf(false) }

    LaunchedEffect(existing?.id) {
        val task = existing ?: return@LaunchedEffect
        if (initialized) return@LaunchedEffect
        title = task.title
        note = task.note
        val expiredLater = task.mode == TaskMode.LATER &&
            task.availableDate?.let { !it.isAfter(LocalDate.now()) } == true
        modeIndex = if (expiredLater) TaskMode.NORMAL.ordinal else task.mode.ordinal
        availableEpochDay = if (expiredLater) null else task.availableDate?.toEpochDay()
        countdown = task.showCountdown
        reminderEpochDay = task.reminderAt?.toLocalDate()?.toEpochDay()
        dueEpochDay = task.dueDate?.toEpochDay()
        priorityIndex = task.priority.ordinal
        repeatIndex = RepeatRules.indexOf(task.repeatRule).coerceAtLeast(0)
        dueSecondOfDay = task.dueTime?.toLocalTime()?.toSecondOfDay()
        reminderSecondOfDay = task.reminderAt?.toLocalTime()?.toSecondOfDay()
        selectedTagIds = task.tagIds
        selectedListId = task.listId
        initialized = true
    }

    val loadedTask = existing
    val editQueue = if (taskId != null && loadedTask != null) {
        viewModel<TaskEditQueue>(
            key = "task-editor-$taskId",
            factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TaskEditQueue(repository, reminderScheduler, loadedTask) as T
            },
        )
    } else null
    LaunchedEffect(editQueue) {
        val task = loadedTask
        if (task != null && task.mode == TaskMode.LATER &&
            task.availableDate?.let { !it.isAfter(LocalDate.now()) } == true) {
            editQueue?.update { it.copy(mode = TaskMode.NORMAL, availableDate = null) }
        }
    }
    fun updateSchedule() {
        val date = dueEpochDay?.let(LocalDate::ofEpochDay)
        val time = dueSecondOfDay?.let { LocalTime.ofSecondOfDay(it.toLong()) }
        val reminder = reminderSecondOfDay?.let { LocalTime.ofSecondOfDay(it.toLong()) }
        val repeat = RepeatRules[repeatIndex]
        val reminderDate = reminderEpochDay?.let(LocalDate::ofEpochDay)
        val countdownEnabled = countdown && date != null
        editQueue?.update {
            it.copy(
                dueDate = date,
                dueTime = time?.let { value -> date?.atTime(value) },
                reminderAt = reminder?.let { value -> reminderDate?.atTime(value) },
                showCountdown = countdownEnabled,
                repeatRule = repeat,
            )
        }
    }
    fun finishEditing() {
        val queue = editQueue
        if (leaving) return
        leaving = true
        if (queue == null) onDone() else queue.afterPending { onDone() }
    }
    BackHandler(enabled = sheetVisible == null && taskId != null) { finishEditing() }

    val canEdit = taskId == null || (initialized && editQueue != null && !leaving)
    val canSave = title.isNotBlank() && !saving && canEdit

    fun saveTask() {
        if (taskId != null || title.isBlank() || saving) return
        val dueTime = selectedTime?.let { selectedDate?.atTime(it) }
        val reminderAt = selectedReminderTime?.let { reminderEpochDay?.let(LocalDate::ofEpochDay)?.atTime(it) }
        val listId = if (observedLists?.none { it.id == selectedListId } == true) INBOX_LIST_ID else selectedListId
        val task = Task(listId = listId, title = title.trim()).copy(
            listId = listId, title = title.trim(), note = note.trim(), dueDate = selectedDate,
            priority = TaskPriority.entries[priorityIndex],
            repeatRule = RepeatRules[repeatIndex],
            reminderAt = reminderAt,
            dueTime = dueTime,
            tagIds = selectedTagIds,
            mode = TaskMode.entries[modeIndex], availableDate = availableEpochDay?.let(LocalDate::ofEpochDay),
            showCountdown = countdown && selectedDate != null,
        )
        val subtasks = newSubtaskTitles
        saving = true
        scope.launch {
            try {
                repository.create(task)
                subtasks.forEach { childTitle ->
                    repository.create(Task(listId = task.listId, parentId = task.id, title = childTitle, dueDate = task.dueDate))
                }
                reminderScheduler.cancel(task.id)
                reminderAt?.takeIf { task.status == TaskStatus.ACTIVE && task.mode != TaskMode.RECORD && it.isAfter(LocalDateTime.now()) }?.let {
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
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextField(
                        value = title,
                        onValueChange = { value ->
                            title = value
                            if (value.isNotBlank()) editQueue?.update { it.copy(title = value.trim()) }
                        },
                        label = "任务标题", singleLine = true, enabled = canEdit, modifier = Modifier.fillMaxWidth(),
                    )
                    TextField(
                        value = note,
                        onValueChange = { value ->
                            note = value
                            editQueue?.update { it.copy(note = value.trim()) }
                        },
                        label = "备注", enabled = canEdit, modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item {
                Card(modifier = Modifier.padding(horizontal = 12.dp)) {
                    OverlayDropdownPreference(title = "类型", enabled = canEdit, items = listOf("普通待办", "以后再做", "仅记录"), selectedIndex = modeIndex,
                        onSelectedIndexChange = { index ->
                            if (index == TaskMode.LATER.ordinal && availableEpochDay != null &&
                                dueEpochDay?.let { availableEpochDay!! > it } == true) {
                                showAvailableDialog = true
                            } else {
                                modeIndex = index
                                dateConflict = false
                                if (index == TaskMode.NORMAL.ordinal) availableEpochDay = null
                                editQueue?.update {
                                    it.copy(
                                        mode = TaskMode.entries[index],
                                        availableDate = if (index == TaskMode.NORMAL.ordinal) null else it.availableDate,
                                    )
                                }
                            }
                        })
                    if (modeIndex == TaskMode.LATER.ordinal) BasicComponent(
                        title = "可做日期", summary = availableEpochDay?.let { LocalDate.ofEpochDay(it).displayDate() } ?: "未设置，手动恢复",
                        endActions = { Icon(MiuixIcons.ChevronForward, contentDescription = null) },
                        onClick = if (canEdit) ({ showAvailableDialog = true }) else null,
                    )
                }
            }
            if (modeIndex != TaskMode.RECORD.ordinal) item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    val dateRow: @Composable () -> Unit = {
                        BasicComponent(
                            title = "截止日期",
                            summary = buildString {
                                append(selectedDate?.displayDate() ?: "未设置日期")
                                selectedTime?.let { append(" · ${it.toString().take(5)}") }
                                if (countdown && selectedDate != null) append(" · 倒计时")
                            },
                            endActions = {
                                Icon(
                                    MiuixIcons.ChevronForward,
                                    contentDescription = if (scheduleExpanded) "收起日期选项" else "展开日期选项",
                                    modifier = Modifier.rotate(if (scheduleExpanded) 90f else 0f),
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                )
                            },
                            onClick = if (canEdit) ({
                                if (sheetVisible != null) {
                                    focusManager.clearFocus()
                                    showScheduleDialog = true
                                } else {
                                    scheduleExpanded = !scheduleExpanded
                                }
                            }) else null,
                        )
                    }
                    val datePicker: @Composable () -> Unit = {
                        TaskSchedulePicker(
                            date = selectedDate,
                            time = selectedTime,
                            repeatIndex = repeatIndex,
                            onDateChange = { date ->
                                if (modeIndex == TaskMode.LATER.ordinal && date != null &&
                                    availableEpochDay?.let { it > date.toEpochDay() } == true) {
                                    dateConflict = true
                                } else {
                                    dateConflict = false
                                    dueEpochDay = date?.toEpochDay()
                                    if (date == null) {
                                        dueSecondOfDay = null
                                        countdown = false
                                    }
                                    updateSchedule()
                                }
                            },
                            onTimeChange = {
                                dueSecondOfDay = it?.toSecondOfDay()
                                updateSchedule()
                            },
                            onRepeatChange = {
                                repeatIndex = it
                                updateSchedule()
                            },
                            showCountdown = countdown,
                            onCountdownChange = {
                                countdown = it
                                updateSchedule()
                            },
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    Card {
                        dateRow()
                        BasicComponent(
                            title = "提醒",
                            summary = reminderEpochDay?.let { day ->
                                selectedReminderTime?.let { time ->
                                    val date = LocalDate.ofEpochDay(day)
                                    val expired = !date.atTime(time).isAfter(LocalDateTime.now())
                                    "${date.displayDate()} ${time.toString().take(5)}" + if (expired) " · 已过期，不会提醒" else ""
                                }
                            } ?: "无",
                            endActions = { Icon(MiuixIcons.ChevronForward, contentDescription = null) },
                            onClick = if (canEdit) ({ showReminderDialog = true }) else null,
                        )
                    }
                    if (dateConflict) Text("可做日期不能晚于截止日期，请调整日期", color = MiuixTheme.colorScheme.error)
                    if (sheetVisible == null && scheduleExpanded && canEdit) datePicker()
                }
            }
            item {
                if (sheetVisible == null) SmallTitle("任务属性")
                Card(modifier = Modifier.padding(horizontal = 12.dp)) {
                    OverlayDropdownPreference(
                        title = "清单",
                        enabled = canEdit,
                        items = lists.map(TaskList::name),
                        selectedIndex = lists.indexOfFirst { it.id == selectedListId }.coerceAtLeast(0),
                        onSelectedIndexChange = { index ->
                            lists.getOrNull(index)?.let { list ->
                                selectedListId = list.id
                                editQueue?.update { it.copy(listId = list.id) }
                            }
                        },
                    )
                    if (modeIndex != TaskMode.RECORD.ordinal) OverlayDropdownPreference(
                        title = "优先级",
                        enabled = canEdit,
                        items = listOf("无", "低", "中", "高"),
                        selectedIndex = priorityIndex,
                        onSelectedIndexChange = { index ->
                            priorityIndex = index
                            editQueue?.update { it.copy(priority = TaskPriority.entries[index]) }
                        },
                    )
                    val keepMultipleTags = selectedTagIds.size > 1
                    val tagOptions = buildList {
                        if (keepMultipleTags) add("保留现有的 ${selectedTagIds.size} 个标签")
                        add("无标签")
                        addAll(tags.map { it.name })
                    }
                    val selectedTagIndex = when {
                        keepMultipleTags -> 0
                        selectedTagIds.isEmpty() -> 0
                        else -> tags.indexOfFirst { it.id in selectedTagIds }.let { if (it < 0) 0 else it + 1 }
                    }
                    OverlayDropdownPreference(
                        title = "标签",
                        enabled = canEdit,
                        items = tagOptions,
                        selectedIndex = selectedTagIndex,
                        onSelectedIndexChange = { index ->
                            when {
                                keepMultipleTags && index == 0 -> Unit
                                index == if (keepMultipleTags) 1 else 0 -> selectedTagIds = emptySet()
                                else -> tags.getOrNull(index - if (keepMultipleTags) 2 else 1)?.let { tag -> selectedTagIds = setOf(tag.id) }
                            }
                            val ids = selectedTagIds
                            editQueue?.update { it.copy(tagIds = ids) }
                        },
                    )
                }
            }
            if (modeIndex != TaskMode.RECORD.ordinal || childTasks.isNotEmpty() || newSubtaskTitles.isNotEmpty()) item {
                if (sheetVisible == null) SmallTitle("子任务")
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    childTasks.forEach { child ->
                        val openChild = {
                            if (!leaving) {
                                leaving = true
                                editQueue?.afterPending {
                                    onEditSubtask(child.id)
                                    leaving = false
                                }
                            }
                        }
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
                            task = child,
                            listName = lists.firstOrNull { it.id == child.listId }?.name.orEmpty(),
                            onToggle = toggleChild,
                            onClick = openChild,
                        )
                    }
                    newSubtaskTitles.forEach { child ->
                        TaskRow(
                            task = Task(listId = selectedListId, title = child, dueDate = selectedDate),
                            listName = lists.firstOrNull { it.id == selectedListId }?.name.orEmpty(),
                            onToggle = {}, onClick = {},
                        )
                    }
                    if (modeIndex != TaskMode.RECORD.ordinal) Card {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            TextField(value = subtaskDraft, onValueChange = { subtaskDraft = it }, label = "添加子任务", singleLine = true, enabled = canEdit, modifier = Modifier.weight(1f))
                            TextButton(
                                text = "添加",
                                enabled = canEdit,
                                onClick = {
                                    if (subtaskDraft.isNotBlank()) {
                                        val childTitle = subtaskDraft.trim()
                                        if (taskId != null) editQueue?.addChild(childTitle)
                                        else newSubtaskTitles = ArrayList(newSubtaskTitles + childTitle)
                                        subtaskDraft = ""
                                    }
                                },
                            )
                        }
                    }
                }
            }
            if (sheetVisible == null && taskId == null) item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton("取消", onClick = onDone, modifier = Modifier.weight(1f))
                    TextButton("保存", onClick = { latestSave() }, enabled = canSave, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                }
            }
            if (editQueue?.failed == true) item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("保存失败，请重试", color = MiuixTheme.colorScheme.error, modifier = Modifier.weight(1f))
                    TextButton("重试", onClick = { editQueue.retry() })
                }
            }
        }
    }
    if (sheetVisible != null) {
        OverlayBottomSheet(
            show = sheetVisible,
            title = "新建任务",
            backgroundColor = MiuixTheme.colorScheme.surface,
            startAction = {
                IconButton(onClick = onDone, enabled = !saving && sheetVisible, minWidth = 48.dp, minHeight = 48.dp) {
                    Icon(MiuixIcons.Close, contentDescription = "取消")
                }
            },
            endAction = {
                val enabled = canSave && sheetVisible
                IconButton(onClick = { latestSave() }, enabled = enabled, minWidth = 48.dp, minHeight = 48.dp) {
                    Icon(MiuixIcons.Ok, contentDescription = "保存")
                }
            },
            allowDismiss = !saving,
            onDismissRequest = onDone,
            onDismissFinished = onSheetDismissFinished,
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().imePadding().navigationBarsPadding()) {
                form(Modifier.fillMaxWidth().heightIn(max = maxHeight * 0.88f), PaddingValues(vertical = 12.dp))
            }
        }
    } else {
        Scaffold(
            topBar = {
                TodoTopAppBar(
                    title = if (taskId == null) "新建任务" else "编辑任务",
                    navigationIcon = { BackNavigationButton { if (taskId != null) finishEditing() else onDone() } },
                    actions = {
                        if (existing != null && taskId != null) {
                            val loaded = existing!!
                            OverlayIconDropdownMenu(
                                enabled = !leaving,
                                entry = DropdownEntry(buildList {
                                    if (loaded.status != TaskStatus.ARCHIVED && modeIndex != TaskMode.RECORD.ordinal) {
                                        add(DropdownItem(text = "放弃", onClick = {
                                            leaving = true
                                            editQueue?.afterPending {
                                                repository.archive(loaded.id)
                                                reminderScheduler.cancel(loaded.id)
                                                childTasks.forEach { reminderScheduler.cancel(it.id) }
                                                onDone()
                                            }
                                        }))
                                    }
                                    add(DropdownItem(text = "删除", onClick = { showDeleteDialog = true }))
                                }),
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "更多操作")
                            }
                        }
                    },
                )
            },
        ) { padding -> form(Modifier, padding) }
    }
    if (showScheduleDialog) {
        var draftDay by rememberSaveable { mutableStateOf(dueEpochDay) }
        var draftSecond by rememberSaveable { mutableStateOf(dueSecondOfDay) }
        var draftCountdown by rememberSaveable { mutableStateOf(countdown) }
        var draftRepeat by rememberSaveable { mutableStateOf(repeatIndex) }
        val draftDate = draftDay?.let(LocalDate::ofEpochDay)
        val draftTime = draftSecond?.let { LocalTime.ofSecondOfDay(it.toLong()) }
        WindowDialog(show = true, title = "截止日期", onDismissRequest = { showScheduleDialog = false }) {
            Column(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f, fill = false).heightIn(max = 500.dp).verticalScroll(rememberScrollState())) {
                    TaskSchedulePicker(
                        date = draftDate, time = draftTime, repeatIndex = draftRepeat,
                        onDateChange = { date ->
                            draftDay = date?.toEpochDay()
                            if (date == null) {
                                draftSecond = null
                                draftCountdown = false
                            }
                        },
                        onTimeChange = { draftSecond = it?.toSecondOfDay() },
                        onRepeatChange = { draftRepeat = it }, inDialog = true, showCountdown = draftCountdown, onCountdownChange = { draftCountdown = it },
                    )
                }
                val conflict = modeIndex == TaskMode.LATER.ordinal && draftDay != null &&
                    availableEpochDay?.let { it > draftDay!! } == true
                if (conflict) Text("可做日期不能晚于截止日期，请调整日期", color = MiuixTheme.colorScheme.error)
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton("取消", onClick = { showScheduleDialog = false }, modifier = Modifier.weight(1f))
                    TextButton("确定", enabled = !conflict, onClick = {
                        dueEpochDay = draftDay
                        dueSecondOfDay = draftSecond
                        repeatIndex = draftRepeat
                        countdown = draftCountdown
                        updateSchedule()
                        showScheduleDialog = false
                    }, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                }
            }
        }
    }
    if (showAvailableDialog) {
        var day by rememberSaveable { mutableStateOf(availableEpochDay) }
        WindowDialog(show = true, title = "可做日期", onDismissRequest = { showAvailableDialog = false }) {
            Column {
                Column(Modifier.weight(1f, fill = false).heightIn(max = 500.dp).verticalScroll(rememberScrollState())) {
                    TaskCalendarPicker(date = day?.let(LocalDate::ofEpochDay), onDateChange = { day = it?.toEpochDay() })
                }
                val conflict = day != null && dueEpochDay?.let { day!! > it } == true
                if (conflict) Text("可做日期不能晚于截止日期，请调整日期", color = MiuixTheme.colorScheme.error)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton("取消", onClick = { showAvailableDialog = false }, modifier = Modifier.weight(1f))
                    TextButton("确定", enabled = !conflict, onClick = {
                        availableEpochDay = day
                        val selected = day?.let(LocalDate::ofEpochDay)
                        editQueue?.update { it.copy(availableDate = selected) }
                        dateConflict = false
                        showAvailableDialog = false
                    }, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                }
            }
        }
    }
    if (showReminderDialog) {
        var day by rememberSaveable { mutableStateOf(reminderEpochDay ?: LocalDate.now().toEpochDay()) }
        var second by rememberSaveable { mutableStateOf(reminderSecondOfDay ?: LocalTime.of(9, 0).toSecondOfDay()) }
        var showTime by rememberSaveable { mutableStateOf(false) }
        WindowDialog(show = true, title = "提醒日期和时间", onDismissRequest = { showReminderDialog = false }) {
            Column {
                Column(Modifier.weight(1f, fill = false).heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                    TaskCalendarPicker(date = LocalDate.ofEpochDay(day), onDateChange = { if (it != null) day = it.toEpochDay() }, canClear = false)
                    BasicComponent(title = "提醒时间", summary = LocalTime.ofSecondOfDay(second.toLong()).toString().take(5), onClick = { showTime = true })
                }
                val reminderInPast = !LocalDate.ofEpochDay(day)
                    .atTime(LocalTime.ofSecondOfDay(second.toLong())).isAfter(LocalDateTime.now())
                if (reminderInPast) Text("提醒时间已过，请选择未来的时间", color = MiuixTheme.colorScheme.error)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton("清除", onClick = {
                        reminderEpochDay = null
                        reminderSecondOfDay = null
                        updateSchedule()
                        showReminderDialog = false
                    }, modifier = Modifier.weight(1f))
                    TextButton("取消", onClick = { showReminderDialog = false }, modifier = Modifier.weight(1f))
                    TextButton("确定", enabled = !reminderInPast, onClick = {
                        reminderEpochDay = day
                        reminderSecondOfDay = second
                        updateSchedule()
                        showReminderDialog = false
                    }, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                }
            }
        }
        if (showTime) TimeWheelDialog(title = "提醒时间", initialTime = LocalTime.ofSecondOfDay(second.toLong()), canClear = false,
            onDismiss = { showTime = false }, onClear = {}, onConfirm = { second = it.toSecondOfDay(); showTime = false })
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
                            val deletedId = existing!!.id
                            showDeleteDialog = false
                            leaving = true
                            editQueue?.afterPending {
                                repository.delete(deletedId)
                                reminderScheduler.cancel(deletedId)
                                childTasks.forEach { reminderScheduler.cancel(it.id) }
                                onDone()
                            }
                        }, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                    }
                }
            }
        }
    }
}
