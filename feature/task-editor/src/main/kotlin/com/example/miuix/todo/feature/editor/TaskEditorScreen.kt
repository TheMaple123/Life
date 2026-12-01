package com.example.miuix.todo.feature.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.domain.ReminderSpec
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskList
import com.example.miuix.todo.core.model.TaskPriority
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.designsystem.BackNavigationButton
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

@Composable
fun TaskEditorScreen(
    repository: TaskRepository,
    reminderScheduler: ReminderScheduler,
    taskId: String?,
    initialEpochDay: Long?,
    onDone: () -> Unit,
) {
    val existing by (taskId?.let(repository::observeTask) ?: kotlinx.coroutines.flow.flowOf(null))
        .collectAsStateWithLifecycle(initialValue = null)
    val tags by repository.observeTags().collectAsStateWithLifecycle(emptyList())
    val lists by repository.observeLists().collectAsStateWithLifecycle(emptyList())
    val childTaskFlow = remember(taskId) {
        taskId?.let { repository.observeTasks(TaskQuery(parentId = it, includeCompleted = true)) }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }
    val childTasks by childTaskFlow.collectAsStateWithLifecycle(emptyList())
    var title by rememberSaveable(taskId) { mutableStateOf("") }
    var note by rememberSaveable(taskId) { mutableStateOf("") }
    var dueEpochDay by rememberSaveable(taskId) { mutableStateOf(initialEpochDay) }
    var priorityIndex by rememberSaveable(taskId) { mutableStateOf(0) }
    var repeatIndex by rememberSaveable(taskId) { mutableStateOf(0) }
    var reminderEnabled by rememberSaveable(taskId) { mutableStateOf(false) }
    var dueTimeText by rememberSaveable(taskId) { mutableStateOf("") }
    var reminderTimeText by rememberSaveable(taskId) { mutableStateOf("09:00") }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var initialized by rememberSaveable(taskId) { mutableStateOf(false) }
    var selectedTagIds by remember(taskId) { mutableStateOf(emptySet<String>()) }
    var selectedListId by rememberSaveable(taskId) { mutableStateOf("inbox") }
    var subtaskDraft by rememberSaveable(taskId) { mutableStateOf("") }
    val newSubtaskTitles = remember(taskId) { mutableStateListOf<String>() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(existing?.id) {
        val task = existing ?: return@LaunchedEffect
        if (initialized) return@LaunchedEffect
        title = task.title
        note = task.note
        dueEpochDay = task.dueDate?.toEpochDay()
        priorityIndex = task.priority.ordinal
        repeatIndex = listOf(null, "DAILY", "WEEKLY").indexOf(task.repeatRule).coerceAtLeast(0)
        reminderEnabled = task.reminderAt != null
        dueTimeText = task.dueTime?.toLocalTime()?.toString()?.take(5).orEmpty()
        reminderTimeText = task.reminderAt?.toLocalTime()?.toString()?.take(5) ?: "09:00"
        selectedTagIds = task.tagIds
        selectedListId = task.listId
        initialized = true
    }

    Scaffold(
        topBar = {
            TodoTopAppBar(
                title = if (taskId == null) "新建任务" else "编辑任务",
                navigationIcon = { BackNavigationButton(onDone) },
            )
        },
    ) { padding ->
        LazyColumn(contentPadding = padding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                TextField(value = title, onValueChange = { title = it }, label = "任务标题", singleLine = true, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp))
            }
            item {
                TextField(value = note, onValueChange = { note = it }, label = "备注", modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp))
            }
            item {
                SmallTitle("日期")
                Card(modifier = Modifier.padding(horizontal = 12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        TextButton(text = "今天", onClick = { dueEpochDay = LocalDate.now().toEpochDay() }, modifier = Modifier.weight(1f))
                        TextButton(text = "明天", onClick = { dueEpochDay = LocalDate.now().plusDays(1).toEpochDay() }, modifier = Modifier.weight(1f))
                        TextButton(text = "无日期", onClick = { dueEpochDay = null; reminderEnabled = false }, modifier = Modifier.weight(1f))
                    }
                    Text(
                        text = dueEpochDay?.let { "截止日期：${LocalDate.ofEpochDay(it)}" } ?: "尚未设置截止日期",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                    TextField(
                        value = dueTimeText,
                        onValueChange = { dueTimeText = it },
                        label = "时间（HH:mm，可选）",
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    )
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
                    OverlayDropdownPreference(
                        title = "重复",
                        items = listOf("不重复", "每天", "每周"),
                        selectedIndex = repeatIndex,
                        onSelectedIndexChange = { repeatIndex = it },
                    )
                    SwitchPreference(
                        title = "到期日提醒",
                        summary = if (dueEpochDay == null) "请先设置截止日期" else "在指定时间发送通知",
                        checked = reminderEnabled,
                        enabled = dueEpochDay != null,
                        onCheckedChange = { reminderEnabled = it },
                    )
                    if (reminderEnabled && dueEpochDay != null) {
                        TextField(
                            value = reminderTimeText,
                            onValueChange = { reminderTimeText = it },
                            label = "提醒时间（HH:mm）",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                    tags.forEach { tag ->
                        CheckboxPreference(
                            title = "#${tag.name}",
                            checked = tag.id in selectedTagIds,
                            onCheckedChange = { checked ->
                                selectedTagIds = if (checked) selectedTagIds + tag.id else selectedTagIds - tag.id
                            },
                        )
                    }
                }
            }
            item {
                SmallTitle("子任务")
                Card(modifier = Modifier.padding(horizontal = 12.dp)) {
                    if (childTasks.isNotEmpty()) {
                        childTasks.forEach { child ->
                            CheckboxPreference(
                                title = child.title,
                                checked = child.status.name == "COMPLETED",
                                onCheckedChange = { checked -> scope.launch { repository.complete(child.id, checked) } },
                            )
                        }
                    }
                    newSubtaskTitles.forEach { child ->
                        Text(text = child, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                        TextField(value = subtaskDraft, onValueChange = { subtaskDraft = it }, label = "添加子任务", singleLine = true, modifier = Modifier.weight(1f))
                        TextButton(
                            text = "添加",
                            onClick = {
                                if (subtaskDraft.isNotBlank()) {
                                    newSubtaskTitles += subtaskDraft.trim()
                                    subtaskDraft = ""
                                }
                            },
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    if (existing != null) {
                        TextButton(
                            text = "归档",
                            onClick = {
                                scope.launch {
                                    repository.archive(existing!!.id)
                                    reminderScheduler.cancel(existing!!.id)
                                    childTasks.forEach { reminderScheduler.cancel(it.id) }
                                    onDone()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = "删除",
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    TextButton(text = "取消", onClick = onDone, modifier = Modifier.weight(1f))
                    TextButton(
                        text = "保存",
                        onClick = {
                            if (title.isNotBlank()) {
                                scope.launch {
                                    val dueDate = dueEpochDay?.let(LocalDate::ofEpochDay)
                                    val dueTime = dueTimeText.toLocalTimeOrNull()
                                    val reminderTime = reminderTimeText.toLocalTimeOrNull() ?: java.time.LocalTime.of(9, 0)
                                    val reminderAt = dueDate?.atTime(reminderTime)?.takeIf { reminderEnabled }
                                    val task = existing?.copy(
                                        title = title.trim(), note = note.trim(), dueDate = dueDate,
                                        priority = TaskPriority.entries[priorityIndex],
                                        repeatRule = listOf(null, "DAILY", "WEEKLY")[repeatIndex],
                                        reminderAt = reminderAt,
                                        dueTime = dueDate?.let { date -> dueTime?.let(date::atTime) },
                                        tagIds = selectedTagIds,
                                    ) ?: Task(
                                        title = title.trim(), note = note.trim(), listId = lists.firstOrNull { it.id == selectedListId }?.id ?: lists.firstOrNull()?.id.orEmpty(), dueDate = dueDate,
                                        priority = TaskPriority.entries[priorityIndex],
                                        repeatRule = listOf(null, "DAILY", "WEEKLY")[repeatIndex],
                                        reminderAt = reminderAt,
                                        dueTime = dueDate?.let { date -> dueTime?.let(date::atTime) },
                                        tagIds = selectedTagIds,
                                    )
                                    if (existing == null) repository.create(task) else repository.update(task)
                                    newSubtaskTitles.forEach { childTitle ->
                                        repository.create(Task(listId = task.listId, parentId = task.id, title = childTitle, dueDate = task.dueDate))
                                    }
                                    reminderScheduler.cancel(task.id)
                                    reminderAt?.let {
                                        reminderScheduler.schedule(
                                            ReminderSpec(task.id, task.title, it.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
                                        )
                                    }
                                    onDone()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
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

private fun String.toLocalTimeOrNull(): java.time.LocalTime? = runCatching { java.time.LocalTime.parse(trim()) }.getOrNull()
