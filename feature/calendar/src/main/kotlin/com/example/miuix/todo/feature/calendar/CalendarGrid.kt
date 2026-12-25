package com.example.miuix.todo.feature.calendar

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.anchoredDraggable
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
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
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Text

private val WeekdayLabels = listOf("一", "二", "三", "四", "五", "六", "日")
private val GutterWidth = 26.dp
internal val CalendarWeekdaysHeight = 34.dp
internal val CalendarGridTopPadding = 2.dp
internal val CalendarHandleHeight = 48.dp
internal val CalendarViewSpring = spring<Float>(stiffness = Spring.StiffnessMediumLow)

@Composable
internal fun CalendarWeekdays(color: Color) {
    Row(Modifier.fillMaxWidth().padding(end = 8.dp).height(CalendarWeekdaysHeight)) {
        Spacer(Modifier.width(GutterWidth))
        WeekdayLabels.forEach { label ->
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Text(label, color = color, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun CalendarPager(
    pager: PagerState,
    expanded: Boolean,
    today: LocalDate,
    anchor: LocalDate,
    rowHeight: Dp,
    tasks: CalendarTasks,
    eventDates: Set<LocalDate>,
    colors: CalendarColors,
    onSelect: (LocalDate) -> Unit,
) {
    HorizontalPager(
        state = pager,
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) { page ->
        val weeks = remember(page, expanded) { calendarWeeks(page, expanded) }
        CalendarCells(weeks, dateOnPage(page, expanded, anchor), today, rowHeight, tasks, eventDates, colors, onSelect = onSelect)
    }
}

@Composable
private fun CalendarCells(
    weeks: List<List<LocalDate?>>,
    selected: LocalDate,
    today: LocalDate,
    rowHeight: Dp,
    tasks: CalendarTasks,
    eventDates: Set<LocalDate>,
    colors: CalendarColors,
    modifier: Modifier = Modifier,
    adjacentDayAlpha: (() -> Float)? = null,
    onSelect: ((LocalDate) -> Unit)? = null,
) {
    val lunar = remember(weeks) { lunarDates(weeks.flatten().filterNotNull()) }
    Column(modifier.fillMaxWidth().padding(end = 8.dp, top = CalendarGridTopPadding)) {
        weeks.forEach { week ->
            Row(Modifier.fillMaxWidth().height(rowHeight), verticalAlignment = Alignment.CenterVertically) {
                val firstOfWeek = week.firstNotNullOf { it }
                WeekNumber(firstOfWeek, selected in week, colors)
                week.forEach { date ->
                    if (date == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        CalendarDay(
                            date = date,
                            lunar = lunar.getValue(date).caption,
                            selected = date == selected,
                            today = date == today,
                            hasItems = date in eventDates || tasks.hasOn(date),
                            colors = colors,
                            modifier = if (adjacentDayAlpha != null && date.month != selected.month) {
                                Modifier.graphicsLayer { alpha = adjacentDayAlpha() }
                            } else Modifier,
                            onClick = onSelect?.let { select -> { select(date) } },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekNumber(date: LocalDate, selected: Boolean, colors: CalendarColors) {
    Box(Modifier.width(GutterWidth).fillMaxHeight()) {
        Text(
            date.get(WeekFields.ISO.weekOfWeekBasedYear()).toString(),
            modifier = Modifier.align(Alignment.Center),
            color = if (selected) colors.accent else colors.secondaryContent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.align(Alignment.CenterEnd).width(1.dp).fillMaxHeight().background(colors.divider))
    }
}

@Composable
private fun RowScope.CalendarDay(
    date: LocalDate,
    lunar: String,
    selected: Boolean,
    today: Boolean,
    hasItems: Boolean,
    colors: CalendarColors,
    modifier: Modifier,
    onClick: (() -> Unit)?,
) {
    val weekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
    val dateColor = when {
        selected -> colors.onSelection
        weekend || today -> colors.accent
        else -> colors.gridContent
    }
    Column(
        modifier = modifier.weight(1f)
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) colors.selection else Color.Transparent)
            .then(if (onClick != null) Modifier.selectable(selected = selected, role = Role.Button, onClick = onClick) else Modifier)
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
            color = if (selected) colors.onSelection else colors.secondaryContent,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            maxLines = 1,
        )
        Box(
            Modifier.padding(top = 2.dp).size(3.dp)
                .background(if (!hasItems) Color.Transparent else if (selected) colors.onSelection else colors.dayMarker, CircleShape),
        )
    }
}

@Composable
internal fun rememberCalendarViewDrag(expanded: Boolean, rowHeight: Dp, weekCount: Int): AnchoredDraggableState<Boolean> {
    val travel = with(LocalDensity.current) { (rowHeight.roundToPx() * (weekCount - 1)).toFloat() }
    val anchors = remember(travel) {
        DraggableAnchors {
            false at 0f
            true at travel
        }
    }
    val state = remember { AnchoredDraggableState(expanded, anchors) }
    SideEffect { state.updateAnchors(anchors, newTarget = state.targetValue) }
    return state
}

@Composable
internal fun CalendarGridAndHandle(
    pager: PagerState,
    expanded: Boolean,
    selected: LocalDate,
    monthWeeks: List<List<LocalDate?>>,
    today: LocalDate,
    anchor: LocalDate,
    rowHeight: Dp,
    tasks: CalendarTasks,
    eventDates: Set<LocalDate>,
    dragState: AnchoredDraggableState<Boolean>?,
    colors: CalendarColors,
    onSelect: (LocalDate) -> Unit,
) {
    val showTransition by remember(dragState, expanded) {
        derivedStateOf {
            dragState?.progress(false, true)?.let { if (expanded) it < 1f else it > 0f } ?: false
        }
    }
    Column {
        if (showTransition && dragState != null) {
            // Clip the month around the selected week as the handle moves between the two heights.
            val focusedRow = monthWeeks.indexOfFirst { selected in it }.coerceAtLeast(0)
            val previewWeeks = remember(monthWeeks, selected, focusedRow) {
                val monday = selected.minusDays((selected.dayOfWeek.value - 1).toLong())
                monthWeeks.mapIndexed { index, week ->
                    if (index == focusedRow) week.mapIndexed { day, date -> date ?: monday.plusDays(day.toLong()) }
                    else week
                }
            }
            CalendarCells(
                previewWeeks, selected, today, rowHeight, tasks, eventDates, colors,
                modifier = Modifier.clearAndSetSemantics {}.clipToBounds().layout { measurable, constraints ->
                    val month = measurable.measure(constraints.copy(minHeight = 0))
                    val row = rowHeight.roundToPx()
                    val hidden = 1f - dragState.progress(false, true)
                    val height = month.height - (row * (monthWeeks.size - 1) * hidden).roundToInt()
                    layout(month.width, height) { month.placeRelative(0, -(row * focusedRow * hidden).roundToInt()) }
                },
                adjacentDayAlpha = { (1f - dragState.progress(false, true) * 4f).coerceAtLeast(0f) },
            )
        } else {
            CalendarPager(pager, expanded, today, anchor, rowHeight, tasks, eventDates, colors, onSelect)
        }
        if (dragState != null) CalendarHandle(expanded, dragState, colors.handle, enabled = !pager.isScrollInProgress)
    }
}

@Composable
private fun CalendarHandle(expanded: Boolean, dragState: AnchoredDraggableState<Boolean>, color: Color, enabled: Boolean) {
    val threshold = with(LocalDensity.current) { 22.dp.toPx() }
    val flingThreshold = with(LocalDensity.current) { 420.dp.toPx() }
    val flingBehavior = remember(dragState, threshold, flingThreshold) {
        object : FlingBehavior {
            override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                val settled = dragState.settledValue
                val offset = dragState.requireOffset()
                val direction = if (settled) -1f else 1f
                val distance = (offset - dragState.anchors.positionOf(settled)) * direction
                // Keep the same threshold when a finger pauses before release and has no velocity.
                val shouldSwitch = distance >= threshold ||
                    (distance >= threshold / 2f && initialVelocity * direction >= flingThreshold)
                val target = if (shouldSwitch) !settled else settled
                val remaining = dragState.anchors.positionOf(target) - offset
                var consumed = 0f
                animate(0f, remaining, animationSpec = CalendarViewSpring) { value, _ ->
                    consumed += scrollBy(value - consumed)
                }
                return 0f
            }
        }
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier.size(width = 120.dp, height = CalendarHandleHeight)
                .anchoredDraggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    enabled = enabled,
                    flingBehavior = flingBehavior,
                )
                .semantics {
                    contentDescription = "日历视图把手"
                    stateDescription = if (expanded) "月视图" else "周视图"
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(width = 36.dp, height = 4.dp).background(color, CircleShape))
        }
    }
}
