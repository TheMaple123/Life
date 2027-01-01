package com.example.miuix.todo.feature.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.model.INBOX_LIST_ID
import com.example.miuix.todo.core.model.Tag
import com.example.miuix.todo.core.model.TaskList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import top.yukonga.miuix.kmp.icon.basic.Check
import top.yukonga.miuix.kmp.icon.basic.Close
import top.yukonga.miuix.kmp.icon.basic.Search
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Alarm
import top.yukonga.miuix.kmp.icon.extended.All
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.ExpandMore
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.icon.extended.Months
import top.yukonga.miuix.kmp.icon.extended.Pin
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.icon.extended.Weeks
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

private enum class CategoryKind(val title: String) { LIST("清单"), TAG("标签") }

private sealed interface CategoryDialog {
    data object Add : CategoryDialog
    data class Edit(val kind: CategoryKind, val id: String? = null, val name: String = "") : CategoryDialog
    data class Delete(val kind: CategoryKind, val id: String, val name: String) : CategoryDialog
}

@Composable
internal fun TaskSidebarOverlay(
    visible: Boolean,
    repository: TaskRepository,
    lists: List<TaskList>,
    tags: List<Tag>,
    view: TaskView,
    categoryId: String?,
    taskCount: (TaskView, String?) -> Int,
    onSelect: (TaskView, String?) -> Unit,
    onSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    var managing by remember { mutableStateOf(false) }
    var tagsExpanded by rememberSaveable { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<CategoryDialog?>(null) }
    val transition = remember { MutableTransitionState(false) }
    transition.targetState = visible
    val normalListState = rememberLazyListState()
    val manageListState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(visible, view) {
        if (visible && view == TaskView.TAG) tagsExpanded = true
    }
    LaunchedEffect(transition.isIdle, visible) {
        if (transition.isIdle && !visible) {
            managing = false
            dialog = null
        }
    }

    if (visible || !transition.isIdle || transition.currentState) {
        val side = if (LocalLayoutDirection.current == LayoutDirection.Ltr) -1 else 1
        Popup(
            alignment = Alignment.TopStart,
            onDismissRequest = { if (managing) managing = false else onDismiss() },
            properties = PopupProperties(focusable = true, dismissOnClickOutside = false),
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val drawerWidth = (maxWidth * 0.87f).coerceAtMost(420.dp)
                val scrimWidth = maxWidth - drawerWidth
                AnimatedVisibility(visibleState = transition, enter = fadeIn(), exit = fadeOut()) {
                    Box(
                        Modifier.fillMaxSize().background(MiuixTheme.colorScheme.windowDimming),
                    ) {
                        Box(
                            Modifier.align(Alignment.CenterEnd).width(scrimWidth).fillMaxHeight()
                                .semantics { contentDescription = "关闭待办侧栏" }
                                .clickable(role = Role.Button, onClick = onDismiss),
                        )
                    }
                }
                AnimatedVisibility(
                    visibleState = transition,
                    modifier = Modifier.align(Alignment.CenterStart).width(drawerWidth).fillMaxHeight(),
                    enter = slideInHorizontally(initialOffsetX = { it * side }),
                    exit = slideOutHorizontally(targetOffsetX = { it * side }),
                ) {
                    Column(
                        Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface)
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (managing) "编辑分类" else "待办",
                                modifier = Modifier.weight(1f).semantics { heading() },
                                style = MiuixTheme.textStyles.title1,
                                color = MiuixTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (managing) {
                                SidebarIconButton(MiuixIcons.Back, "返回待办侧栏") { managing = false }
                            } else {
                                SidebarIconButton(MiuixIcons.Basic.Search, "在待办中搜索", onSearch)
                                SidebarIconButton(MiuixIcons.Alarm, "任务提醒") { onSelect(TaskView.REMINDERS, null) }
                                SidebarIconButton(MiuixIcons.Settings, "打开应用设置", onOpenSettings)
                            }
                        }

                        if (managing) {
                            LazyColumn(
                                state = manageListState,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                item(key = "lists-title") { CategorySectionTitle("清单") }
                                items(lists.filter { it.id != INBOX_LIST_ID }, key = { "list-${it.id}" }) { list ->
                                    CategoryManagementRow(
                                        name = list.name,
                                        icon = MiuixIcons.ListView,
                                        onEdit = { dialog = CategoryDialog.Edit(CategoryKind.LIST, list.id, list.name) },
                                        onDelete = { dialog = CategoryDialog.Delete(CategoryKind.LIST, list.id, list.name) },
                                    )
                                }
                                if (lists.none { it.id != INBOX_LIST_ID }) {
                                    item(key = "lists-empty") { CategorySectionTitle("还没有自定义清单") }
                                }
                                item(key = "tags-title") { CategorySectionTitle("标签") }
                                items(tags, key = { "tag-${it.id}" }) { tag ->
                                    CategoryManagementRow(
                                        name = tag.name,
                                        icon = MiuixIcons.Pin,
                                        onEdit = { dialog = CategoryDialog.Edit(CategoryKind.TAG, tag.id, tag.name) },
                                        onDelete = { dialog = CategoryDialog.Delete(CategoryKind.TAG, tag.id, tag.name) },
                                    )
                                }
                                if (tags.isEmpty()) item(key = "tags-empty") { CategorySectionTitle("还没有标签") }
                            }
                        } else {
                            LazyColumn(
                                state = normalListState,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                for (type in listOf(TaskView.ALL, TaskView.TODAY, TaskView.NEXT_SEVEN_DAYS, TaskView.INBOX, TaskView.LATER, TaskView.RECORD)) {
                                    item(key = type.name) {
                                        SidebarDestination(type, view, taskCount(type, null)) { onSelect(type, null) }
                                    }
                                }
                                item(key = "tags") {
                                    SidebarRow(
                                        title = "标签",
                                        icon = MiuixIcons.Pin,
                                        accent = true,
                                        selected = view == TaskView.TAG && !tagsExpanded,
                                        expanded = tagsExpanded,
                                        onClick = { tagsExpanded = !tagsExpanded },
                                    )
                                }
                                if (tagsExpanded) {
                                    if (tags.isEmpty()) {
                                        item(key = "tags-empty") { CategorySectionTitle("还没有标签，可从下方添加") }
                                    }
                                    items(tags, key = { "tag-${it.id}" }) { tag ->
                                        SidebarRow(
                                            title = tag.name,
                                            icon = MiuixIcons.Pin,
                                            selected = view == TaskView.TAG && categoryId == tag.id,
                                            count = taskCount(TaskView.TAG, tag.id),
                                            modifier = Modifier.padding(start = 14.dp),
                                            onClick = { onSelect(TaskView.TAG, tag.id) },
                                        )
                                    }
                                }
                                items(lists.filter { it.id != INBOX_LIST_ID }, key = { "list-${it.id}" }) { list ->
                                    SidebarRow(
                                        title = list.name,
                                        icon = MiuixIcons.ListView,
                                        selected = view == TaskView.LIST && categoryId == list.id,
                                        count = taskCount(TaskView.LIST, list.id),
                                        onClick = { onSelect(TaskView.LIST, list.id) },
                                    )
                                }
                                for (type in listOf(TaskView.COMPLETED, TaskView.ARCHIVED)) {
                                    item(key = type.name) {
                                        SidebarDestination(type, view, taskCount(type, null)) { onSelect(type, null) }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(Modifier.padding(horizontal = 20.dp))
                        Row(
                            Modifier.fillMaxWidth().padding(start = 10.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SidebarRow(
                                title = "添加",
                                icon = MiuixIcons.Add,
                                modifier = Modifier.weight(1f),
                                onClick = { dialog = CategoryDialog.Add },
                            )
                            SidebarIconButton(
                                icon = if (managing) MiuixIcons.Basic.Check else MiuixIcons.Tune,
                                label = if (managing) "完成分类编辑" else "编辑各个分类",
                                onClick = { managing = !managing },
                            )
                        }
                    }
                }
            }
        }
    }

    if (visible || dialog != null) {
        CategoryEditor(
            dialog = dialog,
            lists = lists,
            tags = tags,
            onChange = { dialog = it },
            onWrite = { operation, finish ->
                scope.launch {
                    try {
                        when (operation) {
                            is CategoryDialog.Edit -> when (operation.kind) {
                                CategoryKind.LIST -> if (operation.id == null) {
                                    repository.createList(TaskList(name = operation.name))
                                } else {
                                    lists.find { it.id == operation.id }?.let {
                                        repository.updateList(it.copy(name = operation.name))
                                    }
                                }
                                CategoryKind.TAG -> if (operation.id == null) {
                                    repository.createTag(Tag(name = operation.name))
                                    tagsExpanded = true
                                } else {
                                    tags.find { it.id == operation.id }?.let {
                                        repository.updateTag(it.copy(name = operation.name))
                                    }
                                }
                            }
                            is CategoryDialog.Delete -> when (operation.kind) {
                                CategoryKind.LIST -> repository.deleteList(operation.id)
                                CategoryKind.TAG -> repository.deleteTag(operation.id)
                            }
                            CategoryDialog.Add -> Unit
                        }
                        finish(true)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        finish(false)
                    }
                }
            },
        )
    }
}

@Composable
private fun SidebarIconButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, minWidth = 48.dp, minHeight = 48.dp) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun SidebarDestination(type: TaskView, view: TaskView, count: Int?, onClick: () -> Unit) {
    val icon = when (type) {
        TaskView.ALL -> MiuixIcons.All
        TaskView.TODAY -> MiuixIcons.Months
        TaskView.NEXT_SEVEN_DAYS -> MiuixIcons.Weeks
        TaskView.INBOX -> MiuixIcons.Folder
        TaskView.LATER -> MiuixIcons.Alarm
        TaskView.RECORD -> MiuixIcons.Edit
        TaskView.COMPLETED -> MiuixIcons.Basic.Check
        TaskView.ARCHIVED -> MiuixIcons.Basic.Close
        else -> MiuixIcons.ListView
    }
    SidebarRow(title = type.title, icon = icon, accent = true, selected = type == view, count = count, onClick = onClick)
}

@Composable
private fun SidebarRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    selected: Boolean? = null,
    count: Int? = null,
    expanded: Boolean? = null,
) {
    val colors = MiuixTheme.colorScheme
    BasicComponent(
        modifier = modifier
            .squircleClip(14.dp)
            .then(if (selected == true) Modifier.background(colors.primaryContainer) else Modifier)
            .semantics {
                if (selected != null) this.selected = selected
                if (expanded != null) stateDescription = if (expanded) "已展开" else "已折叠"
            },
        startAction = {
            Icon(
                icon,
                contentDescription = null,
                tint = when {
                    selected == true -> colors.onPrimaryContainer
                    accent -> colors.primary
                    else -> colors.onSurface
                },
                modifier = Modifier.padding(end = 8.dp).size(22.dp),
            )
        },
        endActions = {
            when {
                expanded != null -> Icon(
                    imageVector = if (expanded) MiuixIcons.ExpandMore else MiuixIcons.Basic.ArrowRight,
                    contentDescription = null,
                    tint = colors.onSurfaceVariantActions,
                    modifier = Modifier.size(18.dp),
                )
                count != null -> Text(
                    count.toString(),
                    style = MiuixTheme.textStyles.body2,
                    color = if (selected == true) colors.onPrimaryContainer else colors.onSurfaceVariantSummary,
                )
            }
        },
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        onClick = onClick,
        role = Role.Button,
    ) {
        Text(
            title,
            style = MiuixTheme.textStyles.headline1,
            color = if (selected == true) colors.onPrimaryContainer else colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CategorySectionTitle(title: String) {
    Text(
        title,
        modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 6.dp),
        style = MiuixTheme.textStyles.subtitle,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}

@Composable
private fun CategoryManagementRow(name: String, icon: ImageVector, onEdit: () -> Unit, onDelete: () -> Unit) {
    BasicComponent(
        title = name,
        startAction = { Icon(icon, null, Modifier.padding(end = 8.dp).size(22.dp)) },
        endActions = {
            SidebarIconButton(MiuixIcons.Edit, "编辑$name", onEdit)
            SidebarIconButton(MiuixIcons.Delete, "删除$name", onDelete)
        },
        insideMargin = PaddingValues(start = 12.dp, end = 0.dp, top = 4.dp, bottom = 4.dp),
    )
}

@Composable
private fun CategoryEditor(
    dialog: CategoryDialog?,
    lists: List<TaskList>,
    tags: List<Tag>,
    onChange: (CategoryDialog?) -> Unit,
    onWrite: (CategoryDialog, (Boolean) -> Unit) -> Unit,
) {
    val edit = dialog as? CategoryDialog.Edit
    val delete = dialog as? CategoryDialog.Delete
    var draft by remember(dialog) { mutableStateOf(edit?.name.orEmpty()) }
    var saving by remember(dialog) { mutableStateOf(false) }
    var failed by remember(dialog) { mutableStateOf(false) }
    val name = draft.trim()
    val duplicate = when (edit?.kind) {
        CategoryKind.LIST -> lists.any { it.id != edit.id && it.name.equals(name, ignoreCase = true) }
        CategoryKind.TAG -> tags.any { it.id != edit.id && it.name.equals(name, ignoreCase = true) }
        null -> false
    }
    val title = when (dialog) {
        CategoryDialog.Add -> "添加分类"
        is CategoryDialog.Edit -> if (dialog.id == null) "新建${dialog.kind.title}" else "编辑${dialog.kind.title}"
        is CategoryDialog.Delete -> "删除${dialog.kind.title}？"
        null -> ""
    }
    WindowDialog(
        show = dialog != null,
        title = title,
        summary = when (delete?.kind) {
            CategoryKind.LIST -> "“${delete.name}”中的任务会移动到收集箱。"
            CategoryKind.TAG -> "任务会保留，并移除“${delete.name}”标签。"
            null -> null
        },
        onDismissRequest = { if (!saving) onChange(null) },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (dialog == CategoryDialog.Add) {
                SidebarRow("新建清单", MiuixIcons.ListView, onClick = { onChange(CategoryDialog.Edit(CategoryKind.LIST)) })
                SidebarRow("新建标签", MiuixIcons.Pin, onClick = { onChange(CategoryDialog.Edit(CategoryKind.TAG)) })
                TextButton("取消", onClick = { onChange(null) }, modifier = Modifier.fillMaxWidth())
            } else {
                if (edit != null) {
                    TextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = "${edit.kind.title}名称",
                        singleLine = true,
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (duplicate || failed) {
                    Text(
                        if (duplicate) "名称已存在" else "未能保存更改，请重试",
                        color = MiuixTheme.colorScheme.error,
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton("取消", onClick = { onChange(null) }, enabled = !saving, modifier = Modifier.weight(1f))
                    TextButton(
                        text = if (delete != null) "删除" else "保存",
                        enabled = !saving && (delete != null || (name.isNotEmpty() && !duplicate)),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        onClick = {
                            val operation = delete ?: edit?.copy(name = name)
                            if (operation != null && !saving) {
                                saving = true
                                failed = false
                                onWrite(operation) { succeeded ->
                                    saving = false
                                    if (succeeded) onChange(null) else failed = true
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}
