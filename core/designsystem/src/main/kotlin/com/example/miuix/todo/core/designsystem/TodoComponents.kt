package com.example.miuix.todo.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.core.model.TaskPriority
import com.example.miuix.todo.core.model.TaskStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CheckboxDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitleDefaults
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Alarm
import top.yukonga.miuix.kmp.theme.MiuixTheme

object TodoPageSpacing {
    val TitleToFirstItem = 18.dp
}

/** [startsWithSectionTitle] assumes the first item is a Miuix SmallTitle with its default margins. */
@Composable
fun TodoTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    color: Color = MiuixTheme.colorScheme.surface,
    titleColor: Color = MiuixTheme.colorScheme.onSurface,
    largeTitle: String = title,
    largeTitleColor: Color = MiuixTheme.colorScheme.onSurface,
    subtitle: String = "",
    subtitleColor: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    scrollBehavior: ScrollBehavior? = null,
    defaultWindowInsetsPadding: Boolean = true,
    startsWithSectionTitle: Boolean = false,
    bottomContent: @Composable () -> Unit = {},
) {
    TopAppBar(
        title = title,
        modifier = modifier,
        color = color,
        titleColor = titleColor,
        largeTitle = largeTitle,
        largeTitleColor = largeTitleColor,
        subtitle = subtitle,
        subtitleColor = subtitleColor,
        navigationIcon = navigationIcon,
        actions = actions,
        scrollBehavior = scrollBehavior,
        defaultWindowInsetsPadding = defaultWindowInsetsPadding,
        titlePadding = TopAppBarDefaults.TitlePadding,
        navigationIconPadding = TopAppBarDefaults.NavigationIconPadding,
        actionIconPadding = TopAppBarDefaults.ActionIconPadding,
        bottomContent = {
            Column {
                if (largeTitle.isNotEmpty()) {
                    val sectionTitlePadding = if (startsWithSectionTitle) {
                        SmallTitleDefaults.InsideMargin.calculateTopPadding()
                    } else {
                        0.dp
                    }
                    val barPadding = if (subtitle.isEmpty()) {
                        TopAppBarDefaults.LargeTitleBottomPadding
                    } else {
                        TopAppBarDefaults.SubtitleBottomPadding
                    }
                    val extraPadding = TodoPageSpacing.TitleToFirstItem - barPadding - sectionTitlePadding
                    Spacer(Modifier.height(extraPadding.coerceAtLeast(0.dp)))
                }
                bottomContent()
            }
        },
    )
}

@Composable
fun BackNavigationButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "返回")
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, topPadding: Dp = 8.dp) {
    Text(text = text, modifier = modifier.padding(start = 12.dp, end = 12.dp, top = topPadding, bottom = 8.dp), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
}

@Composable
fun SummaryCard(title: String, value: String, summary: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        BasicComponent(title = title, summary = summary, endActions = { Text(value, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = MiuixTheme.colorScheme.primary) })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskRow(
    task: Task,
    listName: String,
    children: List<Task> = emptyList(),
    today: LocalDate = LocalDate.now(),
    onToggle: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    completionProgress: State<Float>? = null,
    accentCompletedCheckbox: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val status = task.status
    val inactive = status != TaskStatus.ACTIVE
    val useAccent = status == TaskStatus.COMPLETED && accentCompletedCheckbox
    val checkboxState = when (status) {
        TaskStatus.ACTIVE -> ToggleableState.Off
        TaskStatus.COMPLETED -> ToggleableState.On
        TaskStatus.ARCHIVED -> ToggleableState.Indeterminate
    }
    Card(modifier = modifier, onClick = onClick) {
        BasicComponent(
            startAction = {
                Checkbox(
                    state = checkboxState,
                    onClick = onToggle,
                    colors = CheckboxDefaults.checkboxColors(
                        checkedBackgroundColor = if (useAccent) colors.primary else colors.onSurfaceVariantSummary,
                        checkedForegroundColor = if (useAccent) colors.onPrimary else colors.surfaceContainer,
                    ),
                    modifier = Modifier.semantics {
                        contentDescription = task.title
                        stateDescription = when (status) {
                            TaskStatus.ACTIVE -> "未完成"
                            TaskStatus.COMPLETED -> "已完成"
                            TaskStatus.ARCHIVED -> "已放弃"
                        }
                    },
                )
            },
        ) {
            TaskRowTitle(task.title, inactive, completionProgress)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                FlowRow(
                    modifier = Modifier.weight(1f).alignByBaseline(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    val priority = when (task.priority) {
                        TaskPriority.NONE -> null
                        TaskPriority.LOW -> "!" to "低"
                        TaskPriority.MEDIUM -> "!!" to "中"
                        TaskPriority.HIGH -> "!!!" to "高"
                    }
                    priority?.let { (marks, label) ->
                        Text(
                            marks,
                            modifier = Modifier.alignByBaseline().semantics { contentDescription = "优先级$label" },
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = FontWeight.Bold,
                            color = if (inactive) colors.onSurfaceVariantSummary else colors.primary,
                        )
                    }
                    TaskMetadataText(taskDueLabel(task, today), Modifier.alignByBaseline())
                    task.reminderAt?.let { reminder ->
                        Icon(
                            MiuixIcons.Alarm,
                            contentDescription = "提醒 ${reminder.format(TaskReminderDescriptionFormat)}",
                            modifier = Modifier.alignBy { (it.measuredHeight * 0.8f).toInt() }.size(14.dp),
                            tint = colors.onSurfaceVariantSummary,
                        )
                    }
                    if (children.isNotEmpty()) {
                        Row(modifier = Modifier.alignByBaseline()) {
                            SubtaskIcon(colors.onSurfaceVariantSummary, Modifier.alignBy { (it.measuredHeight * 0.8f).toInt() })
                            Spacer(Modifier.width(3.dp))
                            val active = children.count { it.status == TaskStatus.ACTIVE }
                            TaskMetadataText("$active/${children.size}", Modifier.alignByBaseline())
                        }
                    }
                }
                Text(
                    listName,
                    modifier = Modifier.alignByBaseline().padding(start = 8.dp).widthIn(max = 96.dp),
                    color = colors.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.body2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private val TaskDateFormat = DateTimeFormatter.ofPattern("yyyy年M月d日")
private val TaskTimeFormat = DateTimeFormatter.ofPattern("HH:mm")
private val TaskShortDateFormat = DateTimeFormatter.ofPattern("M月d日")
private val TaskReminderDescriptionFormat = DateTimeFormatter.ofPattern("yyyy年M月d日 HH:mm")

private fun formatTaskDate(date: LocalDate, today: LocalDate): String =
    date.format(if (date.year == today.year) TaskShortDateFormat else TaskDateFormat)

private fun taskDueLabel(task: Task, today: LocalDate): String {
    val date = task.dueDate ?: task.dueTime?.toLocalDate() ?: return "无截止日期"
    val relative = when (ChronoUnit.DAYS.between(today, date)) {
        -2L -> "前天"
        -1L -> "昨天"
        0L -> "今天"
        1L -> "明天"
        2L -> "后天"
        else -> null
    }
    val dateText = listOfNotNull(relative, formatTaskDate(date, today)).joinToString(" ")
    val time = task.dueTime?.format(TaskTimeFormat)
    return listOfNotNull(dateText, time).joinToString(" ")
}

@Composable
private fun TaskMetadataText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
}

@Composable
private fun SubtaskIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(14.dp).semantics { contentDescription = "子待办" }) {
        val stroke = 1.5.dp.toPx()
        val x = size.width * 0.22f
        drawLine(color, Offset(x, size.height * 0.18f), Offset(x, size.height * 0.75f), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(x, size.height * 0.38f), Offset(size.width * 0.67f, size.height * 0.38f), stroke, cap = StrokeCap.Round)
        drawLine(color, Offset(x, size.height * 0.75f), Offset(size.width * 0.67f, size.height * 0.75f), stroke, cap = StrokeCap.Round)
        drawCircle(color, radius = stroke * 0.75f, center = Offset(size.width * 0.82f, size.height * 0.38f))
        drawCircle(color, radius = stroke * 0.75f, center = Offset(size.width * 0.82f, size.height * 0.75f))
    }
}

@Composable
private fun TaskRowTitle(title: String, inactive: Boolean, completionProgress: State<Float>?) {
    val colors = MiuixTheme.colorScheme
    val layout = remember { mutableStateOf<TextLayoutResult?>(null) }
    val strike = if (completionProgress == null) Modifier else Modifier.drawWithContent {
        drawContent()
        val text = layout.value ?: return@drawWithContent
        val progress = completionProgress.value
        val length = ((progress - 0.20f) / 0.55f).coerceIn(0f, 1f)
        val alpha = ((1f - progress) / 0.25f).coerceIn(0f, 1f)
        if (length == 0f || alpha == 0f) return@drawWithContent
        for (line in 0 until text.lineCount) {
            val left = text.getLineLeft(line)
            val right = text.getLineRight(line)
            val rtl = text.getParagraphDirection(text.getLineStart(line)) == ResolvedTextDirection.Rtl
            val start = if (rtl) right else left
            val end = if (rtl) left else right
            val y = text.getLineTop(line) + (text.getLineBaseline(line) - text.getLineTop(line)) * 0.70f
            drawLine(
                color = colors.onSurfaceVariantSummary,
                start = Offset(start, y),
                end = Offset(start + (end - start) * length, y),
                strokeWidth = 1.dp.toPx(),
                alpha = alpha,
            )
        }
    }
    Text(
        text = title,
        color = {
            if (completionProgress != null) {
                lerp(colors.onBackground, colors.onSurfaceVariantSummary, (completionProgress.value * 3f).coerceAtMost(1f))
            } else if (inactive) {
                colors.onSurfaceVariantSummary
            } else {
                colors.onBackground
            }
        },
        modifier = strike,
        fontSize = MiuixTheme.textStyles.headline1.fontSize,
        fontWeight = FontWeight.Medium,
        onTextLayout = { layout.value = it },
    )
}
