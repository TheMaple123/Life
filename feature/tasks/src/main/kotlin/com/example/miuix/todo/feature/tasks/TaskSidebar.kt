package com.example.miuix.todo.feature.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.model.Tag
import com.example.miuix.todo.core.model.TaskList
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.ListView
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

private enum class SidebarItemKind { LIST, TAG }

private data class SidebarEditRequest(
    val kind: SidebarItemKind,
    val id: String? = null,
    val initialName: String = "",
)

private data class SidebarDeleteRequest(
    val kind: SidebarItemKind,
    val id: String,
    val name: String,
)

@Composable
internal fun TaskSidebarOverlay(
    visible: Boolean,
    repository: TaskRepository,
    lists: List<TaskList>,
    tags: List<Tag>,
    selectedListId: String?,
    selectedTagId: String?,
    onSelectList: (String?) -> Unit,
    onSelectTag: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var editRequest by remember { mutableStateOf<SidebarEditRequest?>(null) }
    var deleteRequest by remember { mutableStateOf<SidebarDeleteRequest?>(null) }
    val scope = rememberCoroutineScope()

    if (visible) {
        Popup(
            alignment = Alignment.TopStart,
            onDismissRequest = onDismiss,
            properties = PopupProperties(
                focusable = true,
                dismissOnBackPress = true,
                dismissOnClickOutside = false,
            )) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AnimatedVisibility(
                        visible = visible,
                        modifier = Modifier.fillMaxSize().zIndex(10f),
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.38f))
                                .clickable(onClick = onDismiss),
                        )
                    }

                    AnimatedVisibility(
                        visible = visible,
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(0.86f)
                            .widthIn(max = 360.dp)
                            .zIndex(11f),
                        enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
                        exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
                    )
                    {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp))
                                .background(MiuixTheme.colorScheme.surface)
                                .padding(horizontal = 12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.statusBars)
                                    .padding(top = 12.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "清单与标签",
                                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                IconButton(onClick = onDismiss) {
                                    Icon(MiuixIcons.Close, contentDescription = "关闭侧边栏")
                                }
                            }

                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp,
                                ),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                item(key = "all-tasks") {
                                    SidebarFilterRow(
                                        title = "全部任务",
                                        selected = selectedListId == null && selectedTagId == null,
                                        leading = { Icon(MiuixIcons.ListView, contentDescription = null) },
                                        onClick = {
                                            onSelectList(null)
                                            onSelectTag(null)
                                            onDismiss()
                                        },
                                    )
                                }

                                item(key = "list-header") {
                                    SidebarSectionHeader(
                                        title = "清单",
                                        onAdd = { editRequest = SidebarEditRequest(SidebarItemKind.LIST) },
                                    )
                                }
                                items(lists, key = { "list-${it.id}" }) { list ->
                                    SidebarFilterRow(
                                        title = list.name,
                                        selected = selectedListId == list.id,
                                        leading = {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(list.color.toInt())),
                                            )
                                        },
                                        onClick = {
                                            onSelectList(if (selectedListId == list.id) null else list.id)
                                            onDismiss()
                                        },
                                        onEdit = {
                                            editRequest = SidebarEditRequest(SidebarItemKind.LIST, list.id, list.name)
                                        },
                                        onDelete = if (lists.size > 1) {
                                            { deleteRequest = SidebarDeleteRequest(SidebarItemKind.LIST, list.id, list.name) }
                                        } else {
                                            null
                                        },
                                    )
                                }

                                item(key = "tag-header") {
                                    SidebarSectionHeader(
                                        title = "标签",
                                        onAdd = { editRequest = SidebarEditRequest(SidebarItemKind.TAG) },
                                    )
                                }
                                items(tags, key = { "tag-${it.id}" }) { tag ->
                                    SidebarFilterRow(
                                        title = "${tag.name}",
                                        selected = selectedTagId == tag.id,
                                        leading = { Text("#", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                                        onClick = {
                                            onSelectTag(if (selectedTagId == tag.id) null else tag.id)
                                            onDismiss()
                                        },
                                        onEdit = {
                                            editRequest = SidebarEditRequest(SidebarItemKind.TAG, tag.id, tag.name)
                                        },
                                        onDelete = {
                                            deleteRequest = SidebarDeleteRequest(SidebarItemKind.TAG, tag.id, tag.name)
                                        },
                                    )
                                }
                                item { Spacer(Modifier.size(12.dp)) }
                            }
                        }
                    }
                }
            }
        }

    SidebarEditDialog(
        request = editRequest,
        lists = lists,
        tags = tags,
        onDismiss = { editRequest = null },
        onSave = { request, name ->
            scope.launch {
                when (request.kind) {
                    SidebarItemKind.LIST -> {
                        val existing = lists.firstOrNull { it.id == request.id }
                        if (existing == null) repository.createList(TaskList(name = name))
                        else repository.updateList(existing.copy(name = name))
                    }
                    SidebarItemKind.TAG -> {
                        val existing = tags.firstOrNull { it.id == request.id }
                        if (existing == null) repository.createTag(Tag(name = name))
                        else repository.updateTag(existing.copy(name = name))
                    }
                }
                editRequest = null
            }
        },
    )

    SidebarDeleteDialog(
        request = deleteRequest,
        onDismiss = { deleteRequest = null },
        onDelete = { request ->
            scope.launch {
                when (request.kind) {
                    SidebarItemKind.LIST -> {
                        repository.deleteList(request.id)
                        if (selectedListId == request.id) onSelectList(null)
                    }
                    SidebarItemKind.TAG -> {
                        repository.deleteTag(request.id)
                        if (selectedTagId == request.id) onSelectTag(null)
                    }
                }
                deleteRequest = null
            }
        },
    )
}

@Composable
private fun SidebarSectionHeader(title: String, onAdd: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp, start = 8.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        IconButton(onClick = onAdd, minWidth = 36.dp, minHeight = 36.dp) {
            Icon(MiuixIcons.Add, contentDescription = "新建$title")
        }
    }
}

@Composable
private fun SidebarFilterRow(
    title: String,
    selected: Boolean,
    leading: @Composable () -> Unit,
    onClick: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(
            color = if (selected) MiuixTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
            contentColor = MiuixTheme.colorScheme.onSurface,
        ),
    ) {
        BasicComponent(
            title = title,
            startAction = leading,
            endActions = if (onEdit != null || onDelete != null) {
                {
                    if (onEdit != null) {
                        IconButton(onClick = onEdit, minWidth = 36.dp, minHeight = 36.dp) {
                            Icon(MiuixIcons.Edit, contentDescription = "编辑$title")
                        }
                    }
                    IconButton(
                        onClick = { onDelete?.invoke() },
                        enabled = onDelete != null,
                        minWidth = 36.dp,
                        minHeight = 36.dp,
                    ) {
                        Icon(
                            MiuixIcons.Delete,
                            contentDescription = if (onDelete == null) "至少保留一个清单" else "删除$title",
                            tint = if (onDelete == null) {
                                MiuixTheme.colorScheme.disabledOnSecondaryVariant
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantActions
                            },
                        )
                    }
                }
            } else {
                null
            },
            onClick = onClick,
        )
    }
}

@Composable
private fun SidebarEditDialog(
    request: SidebarEditRequest?,
    lists: List<TaskList>,
    tags: List<Tag>,
    onDismiss: () -> Unit,
    onSave: (SidebarEditRequest, String) -> Unit,
) {
    var draft by remember(request) { mutableStateOf(request?.initialName.orEmpty()) }
    val normalizedName = draft.trim()
    val duplicate = when (request?.kind) {
        SidebarItemKind.LIST -> lists.any { it.id != request.id && it.name.equals(normalizedName, ignoreCase = true) }
        SidebarItemKind.TAG -> tags.any { it.id != request.id && it.name.equals(normalizedName, ignoreCase = true) }
        null -> false
    }
    val canSave = normalizedName.isNotEmpty() && !duplicate
    val itemName = if (request?.kind == SidebarItemKind.LIST) "清单" else "标签"

    WindowDialog(
        show = request != null,
        title = if (request?.id == null) "新建$itemName" else "编辑$itemName",
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextField(
                value = draft,
                onValueChange = { draft = it },
                label = "${itemName}名称",
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (duplicate) Text("名称已存在", color = MiuixTheme.colorScheme.error)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                TextButton("取消", onDismiss, modifier = Modifier.weight(1f))
                TextButton(
                    text = "保存",
                    onClick = { request?.let { onSave(it, normalizedName) } },
                    enabled = canSave,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun SidebarDeleteDialog(
    request: SidebarDeleteRequest?,
    onDismiss: () -> Unit,
    onDelete: (SidebarDeleteRequest) -> Unit,
) {
    val isList = request?.kind == SidebarItemKind.LIST
    WindowDialog(
        show = request != null,
        title = if (isList) "删除清单？" else "删除标签？",
        summary = if (isList) {
            "“${request?.name.orEmpty()}”中的任务会移动到其他清单。"
        } else {
            "任务会保留，但会移除“${request?.name.orEmpty()}”标签。"
        },
        onDismissRequest = onDismiss,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            TextButton("取消", onDismiss, modifier = Modifier.weight(1f))
            TextButton(
                text = "删除",
                onClick = { request?.let(onDelete) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}
