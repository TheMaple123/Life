package com.example.miuix.todo.feature.calendar

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.model.TaskQuery
import com.example.miuix.todo.core.model.TaskStatus
import java.time.LocalDate
import kotlin.math.abs
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun CalendarScreen(
    repository: TaskRepository,
    onEditTask: (String) -> Unit,
    onEditEvent: (String) -> Unit,
    onCreateEvent: (Long) -> Unit,
) {
    val today = LocalDate.now()
    var dateAnchor by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    var expanded by rememberSaveable { mutableStateOf(true) }
    val anchor = LocalDate.ofEpochDay(dateAnchor)
    val pager = key(expanded) {
        rememberPagerState(initialPage = calendarPage(anchor, expanded), pageCount = { calendarPageCount(expanded) })
    }
    val selected = dateOnPage(pager.settledPage, expanded, anchor)
    val titleDate = dateOnPage(pager.currentPage, expanded, anchor)
    val scope = rememberCoroutineScope()

    val tasksFlow = remember(repository) { repository.observeTasks(TaskQuery(includeCompleted = true)) }
    val tasks by tasksFlow.collectAsStateWithLifecycle(emptyList())
    val taskIndex = remember(tasks) { CalendarTasks(tasks) }

    // The selected period and its neighbors share the same event queries while paging.
    val eventsFlow = remember(repository, pager.settledPage, expanded) {
        observeCalendarEvents(repository, pager.settledPage, expanded)
    }
    val events by eventsFlow.collectAsStateWithLifecycle(emptyList())
    val eventsByDate = remember(events) { events.groupBy { it.date } }
    val dayEvents = eventsByDate[selected].orEmpty()
    val dayTasks = remember(taskIndex, selected) { taskIndex.on(selected) }
    val lunar = remember(selected) { lunarDates(listOf(selected)).getValue(selected) }
    val colors = MiuixTheme.colorScheme

    fun toggleView() {
        dateAnchor = selected.toEpochDay()
        expanded = !expanded
    }

    fun goToToday() {
        dateAnchor = today.toEpochDay()
        scope.launch { pager.scrollToPage(calendarPage(today, expanded)) }
    }

    fun stepPage(offset: Int) {
        val target = (pager.settledPage + offset).coerceIn(0, pager.pageCount - 1)
        if (abs(target - pager.currentPage) <= 1) scope.launch { pager.animateScrollToPage(target) }
    }

    Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0)) { padding ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(padding).background(colors.background),
            contentAlignment = Alignment.TopCenter,
        ) {
            val minRowHeight = 50.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
            val rowHeight = ((maxHeight - 210.dp) / 6).coerceAtMost(70.dp).coerceAtLeast(minRowHeight)
            LazyColumn(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "calendar") {
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                            .background(colors.surface)
                            .statusBarsPadding(),
                    ) {
                        CalendarHeader(
                            date = titleDate,
                            showYear = titleDate.year != today.year,
                            expanded = expanded,
                            onCreateEvent = { onCreateEvent(selected.toEpochDay()) },
                            onToday = ::goToToday,
                            onPrevious = { stepPage(-1) },
                            onNext = { stepPage(1) },
                            onToggle = ::toggleView,
                        )
                        CalendarWeekdays()
                        Column(Modifier.animateContentSize()) {
                            CalendarPager(
                                pager = pager,
                                expanded = expanded,
                                today = today,
                                anchor = anchor,
                                rowHeight = rowHeight,
                                tasks = taskIndex,
                                eventDates = eventsByDate.keys,
                                onSelect = { dateAnchor = it.toEpochDay() },
                            )
                            CalendarHandle(expanded = expanded, onToggle = ::toggleView)
                        }
                    }
                }
                items(dayEvents, key = { "event-${it.id}" }) { event ->
                    AgendaCard(event.title, selected.displayDate(), Color(event.color)) { onEditEvent(event.id) }
                }
                items(dayTasks, key = { "task-${it.id}" }) { task ->
                    val status = if (task.status == TaskStatus.COMPLETED) "已完成" else "待办"
                    AgendaCard(task.title, "${selected.displayDate()} · $status", colors.primary) { onEditTask(task.id) }
                }
                if (dayEvents.isEmpty() && dayTasks.isEmpty()) {
                    item(key = "empty") {
                        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                            AgendaText("当天没有安排", selected.displayDate())
                        }
                    }
                }
                item(key = "lunar") {
                    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            Text(lunar.fullDate, color = colors.primary, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                            Text(lunar.yearLabel, color = colors.onSurfaceVariantSummary, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarHeader(
    date: LocalDate,
    showYear: Boolean,
    expanded: Boolean,
    onCreateEvent: () -> Unit,
    onToday: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggle: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 22.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).semantics { heading() }) {
            if (showYear) {
                Text("${date.year}年", color = colors.onSurfaceVariantSummary, fontSize = 13.sp)
            }
            Text(
                "${date.monthValue}月",
                color = colors.onSurface,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        IconButton(onClick = onCreateEvent, modifier = Modifier.size(48.dp)) {
            Icon(Icons.Rounded.Add, "新建事件", tint = colors.onSurface, modifier = Modifier.size(28.dp))
        }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(48.dp)) {
                Icon(Icons.Rounded.MoreVert, "更多日历操作", tint = colors.onSurface)
            }
            OverlayListPopup(
                show = menuOpen,
                alignment = PopupPositionProvider.Align.End,
                onDismissRequest = { menuOpen = false },
            ) {
                ListPopupColumn {
                    BasicComponent(title = "回到今天", onClick = { menuOpen = false; onToday() })
                    BasicComponent(title = if (expanded) "上个月" else "上一周", onClick = { menuOpen = false; onPrevious() })
                    BasicComponent(title = if (expanded) "下个月" else "下一周", onClick = { menuOpen = false; onNext() })
                    BasicComponent(title = if (expanded) "切换到周视图" else "切换到月视图", onClick = { menuOpen = false; onToggle() })
                }
            }
        }
    }
}

@Composable
private fun AgendaCard(title: String, subtitle: String, dotColor: Color, onClick: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp), onClick = onClick) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 13.dp)) {
            Box(Modifier.padding(top = 8.dp, end = 10.dp).size(6.dp).background(dotColor, CircleShape))
            AgendaText(title, subtitle, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun AgendaText(title: String, subtitle: String, modifier: Modifier = Modifier.padding(16.dp)) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text(subtitle, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 13.sp)
    }
}
