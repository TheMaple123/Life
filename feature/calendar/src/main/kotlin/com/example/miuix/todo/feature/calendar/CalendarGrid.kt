package com.example.miuix.todo.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.WeekFields
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val WeekdayLabels = listOf("一", "二", "三", "四", "五", "六", "日")
private val GutterWidth = 26.dp

@Composable
internal fun CalendarWeekdays() {
    Row(Modifier.fillMaxWidth().padding(end = 8.dp).height(34.dp)) {
        Spacer(Modifier.width(GutterWidth))
        WeekdayLabels.forEach { label ->
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Text(label, color = MiuixTheme.colorScheme.onSurface, fontSize = 13.sp)
            }
        }
    }
}

@Composable
internal fun CalendarPager(
    pager: PagerState,
    expanded: Boolean,
    today: LocalDate,
    anchor: LocalDate,
    rowHeight: Dp,
    tasks: CalendarTasks,
    eventDates: Set<LocalDate>,
    onSelect: (LocalDate) -> Unit,
) {
    HorizontalPager(
        state = pager,
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) { page ->
        val weeks = remember(page, expanded) { calendarWeeks(page, expanded) }
        val lunar = remember(weeks) { lunarDates(weeks.flatten().filterNotNull()) }
        val selected = dateOnPage(page, expanded, anchor)
        Column(Modifier.fillMaxWidth().padding(end = 8.dp, top = 2.dp)) {
            weeks.forEach { week ->
                Row(Modifier.fillMaxWidth().height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
                    WeekNumber(week.firstNotNullOf { it }, selected in week)
                    week.forEach { date ->
                        if (date == null) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            val hasItems = date in eventDates || tasks.hasOn(date)
                            CalendarDay(date, lunar.getValue(date).caption, date == selected, date == today, hasItems) {
                                onSelect(date)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekNumber(date: LocalDate, selected: Boolean) {
    val colors = MiuixTheme.colorScheme
    Box(Modifier.width(GutterWidth).fillMaxHeight()) {
        Text(
            date.get(WeekFields.ISO.weekOfWeekBasedYear()).toString(),
            modifier = Modifier.align(Alignment.Center),
            color = if (selected) colors.primary else colors.onSurfaceVariantSummary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.align(Alignment.CenterEnd).width(1.dp).fillMaxHeight().background(colors.dividerLine))
    }
}

@Composable
private fun RowScope.CalendarDay(
    date: LocalDate,
    lunar: String,
    selected: Boolean,
    today: Boolean,
    hasItems: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val weekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
    val dateColor = when {
        selected -> colors.onPrimary
        weekend || today -> colors.primary
        else -> colors.onSurface
    }
    Column(
        modifier = Modifier.weight(1f)
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.primary else Color.Transparent)
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "${date.displayDate()}，星期${WeekdayLabels[date.dayOfWeek.value - 1]}，农历$lunar" +
                    (if (today) "，今天" else "") + (if (hasItems) "，有安排" else "")
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        Text(
            date.dayOfMonth.toString(),
            modifier = Modifier.clearAndSetSemantics {},
            color = dateColor,
            fontSize = 21.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Text(
            lunar,
            modifier = Modifier.clearAndSetSemantics {},
            color = if (selected) colors.onPrimary else colors.onSurfaceVariantSummary,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            maxLines = 1,
        )
        Box(
            Modifier.padding(top = 2.dp).size(3.dp)
                .background(if (!hasItems) Color.Transparent else if (selected) colors.onPrimary else colors.primary, CircleShape),
        )
    }
}

@Composable
internal fun CalendarHandle(expanded: Boolean, onToggle: () -> Unit) {
    var drag by remember(expanded) { mutableFloatStateOf(0f) }
    val threshold = with(LocalDensity.current) { 22.dp.toPx() }
    val fling = with(LocalDensity.current) { 420.dp.toPx() }
    val dragState = rememberDraggableState { drag += it }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier.size(width = 120.dp, height = 48.dp)
                .draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    onDragStarted = { drag = 0f },
                    onDragStopped = { velocity ->
                        val direction = if (expanded) -1 else 1
                        if (drag * direction >= threshold ||
                            (drag * direction >= threshold / 2 && velocity * direction >= fling)
                        ) onToggle()
                        drag = 0f
                    },
                )
                .semantics {
                    contentDescription = "日历视图把手"
                    stateDescription = if (expanded) "月视图" else "周视图"
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(width = 36.dp, height = 4.dp).background(MiuixTheme.colorScheme.dividerLine, CircleShape))
        }
    }
}
