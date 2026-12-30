package com.example.miuix.todo.feature.habits

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.designsystem.BackNavigationButton
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import com.example.miuix.todo.core.domain.HabitRepository
import com.example.miuix.todo.core.domain.isCycleCompleteOn
import com.example.miuix.todo.core.domain.isScheduledOn
import com.example.miuix.todo.core.model.Habit
import com.example.miuix.todo.core.model.HabitFrequency
import com.example.miuix.todo.core.model.HabitLog
import com.example.miuix.todo.core.model.HabitNote
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

private val DetailFirstMonth = YearMonth.of(1900, 1)
private const val DetailMonthCount = 201 * 12
private val DetailWeekdays = listOf("日", "一", "二", "三", "四", "五", "六")

@Composable
fun HabitDetailScreen(
    habitId: String,
    repository: HabitRepository,
    onBack: () -> Unit,
    onHabitReminderChanged: suspend (String) -> Unit,
) {
    val habits by remember(repository) { repository.observeHabits() }.collectAsStateWithLifecycle(initialValue = null)
    val habit = habits?.firstOrNull { it.id == habitId }
    val logs by remember(repository, habitId) { repository.observeLogs(habitId) }.collectAsStateWithLifecycle(emptyList())
    val notes by remember(repository, habitId) { repository.observeNotes(habitId) }.collectAsStateWithLifecycle(emptyList())
    val today = LocalDate.now()
    val scope = rememberCoroutineScope()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var showNewNote by rememberSaveable { mutableStateOf(false) }
    var noteText by rememberSaveable { mutableStateOf("") }
    var noteDay by rememberSaveable { mutableIntStateOf(1) }
    var savingNote by remember { mutableStateOf(false) }
    var noteError by rememberSaveable { mutableStateOf(false) }
    var changingDay by remember { mutableStateOf<LocalDate?>(null) }
    var selectedCheckInDay by rememberSaveable { mutableStateOf<Long?>(null) }
    var showAllMonthNotes by rememberSaveable(habitId) { mutableStateOf(false) }
    var checkInError by remember { mutableStateOf(false) }
    val lastPage = ChronoUnit.MONTHS.between(DetailFirstMonth, YearMonth.from(today))
        .coerceIn(0, (DetailMonthCount - 1).toLong()).toInt()
    val pager = rememberPagerState(
        initialPage = lastPage,
        pageCount = { lastPage + 1 },
    )
    val month = DetailFirstMonth.plusMonths(pager.currentPage.toLong())
    LaunchedEffect(month) { showAllMonthNotes = false }
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TodoTopAppBar(
                title = habit?.title ?: "习惯详情",
                navigationIcon = { BackNavigationButton(onBack) },
            )
        },
    ) { padding ->
        if (habit != null) {
            LazyColumn(
                modifier = Modifier.padding(padding).navigationBarsPadding().padding(horizontal = 12.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = {
                                    if (pager.settledPage > 0) scope.launch { pager.animateScrollToPage(pager.settledPage - 1) }
                                }, enabled = pager.currentPage > 0, minWidth = 48.dp, minHeight = 48.dp) {
                                    Icon(MiuixIcons.ChevronBackward, "上个月")
                                }
                                Text(detailMonthTitle(month, today), modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MiuixTheme.textStyles.title3)
                                IconButton(onClick = {
                                    if (pager.settledPage < pager.pageCount - 1) scope.launch { pager.animateScrollToPage(pager.settledPage + 1) }
                                }, enabled = pager.currentPage < pager.pageCount - 1, minWidth = 48.dp, minHeight = 48.dp) {
                                    Icon(MiuixIcons.ChevronForward, "下个月")
                                }
                            }
                            Row(Modifier.fillMaxWidth()) {
                                DetailWeekdays.forEach { day ->
                                    Text(day, Modifier.weight(1f).padding(vertical = 8.dp), textAlign = TextAlign.Center, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, style = MiuixTheme.textStyles.body2)
                                }
                            }
                            if (checkInError) Text("打卡保存失败，请重试", color = MiuixTheme.colorScheme.error, style = MiuixTheme.textStyles.body2)
                            HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) { page ->
                                DetailMonthGrid(
                                    month = DetailFirstMonth.plusMonths(page.toLong()),
                                    today = today,
                                    startDate = habit.startDate,
                                    completedDates = remember(logs) { logs.filter { it.completed }.map { it.date }.toSet() },
                                    changingDay = changingDay,
                                    onSelectDay = { date ->
                                        if (changingDay == null) {
                                            checkInError = false
                                            selectedCheckInDay = date.toEpochDay()
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
                item { HabitDetailStats(habit, logs, month, today) }
                item {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                            Text("${detailMonthTitle(month, today)}打卡日志", Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MiuixTheme.textStyles.title3)
                            val monthNotes = remember(notes, month) { notes.filter { YearMonth.from(it.date) == month } }
                            val visibleNotes = if (showAllMonthNotes) monthNotes else monthNotes.take(3)
                            if (monthNotes.isEmpty()) {
                                Text("本月还没有日志", Modifier.padding(horizontal = 16.dp, vertical = 12.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            } else {
                                visibleNotes.forEach { note ->
                                    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("${note.date.monthValue}月${note.date.dayOfMonth}日  周${DetailWeekdays[note.date.dayOfWeek.value % 7]}", color = MiuixTheme.colorScheme.onSurfaceVariantSummary, style = MiuixTheme.textStyles.body2)
                                        Text(note.text)
                                    }
                                }
                                if (monthNotes.size > 3) {
                                    TextButton(
                                        text = if (showAllMonthNotes) "收起" else "更多（${monthNotes.size - 3}）",
                                        onClick = { showAllMonthNotes = !showAllMonthNotes },
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                    )
                                }
                            }
                            TextButton("新建", onClick = {
                                noteText = ""
                                noteDay = if (month == YearMonth.from(today)) today.dayOfMonth else 1
                                noteError = false
                                showNewNote = true
                            }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))
                        }
                    }
                }
                item(key = "habit-settings") {
                    HabitSettingsEditor(habit = habit, onSave = {
                        repository.create(it)
                        onHabitReminderChanged(it.id)
                    })
                }
                if (habit.isCycleCompleteOn(today)) {
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("本周期已完成", style = MiuixTheme.textStyles.title3)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton("结束习惯", onClick = { scope.launch { repository.create(habit.copy(active = false)); onHabitReminderChanged(habit.id); onBack() } }, modifier = Modifier.weight(1f))
                                    TextButton("下一周期", onClick = { scope.launch { repository.create(habit.copy(startDate = today)); onHabitReminderChanged(habit.id) } }, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                                }
                            }
                        }
                    }
                }
                item {
                    TextButton("删除习惯", onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth())
                }
            }
            selectedCheckInDay?.let { epochDay ->
                val date = LocalDate.ofEpochDay(epochDay)
                val isCompleted = logs.any { it.date == date && it.completed }
                WindowDialog(
                    show = true,
                    title = "${date.monthValue}月${date.dayOfMonth}日",
                    onDismissRequest = { if (changingDay == null) selectedCheckInDay = null },
                ) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "当前状态：${if (isCompleted) "已完成" else "未完成"}",
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TextButton(
                                text = "未完成",
                                enabled = changingDay == null,
                                onClick = {
                                    changingDay = date
                                    scope.launch {
                                        try {
                                            repository.setProgress(habit.id, date, 0, false)
                                            selectedCheckInDay = null
                                        } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                            throw cancelled
                                        } catch (_: Exception) {
                                            checkInError = true
                                        } finally {
                                            changingDay = null
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = "已完成",
                                enabled = changingDay == null,
                                onClick = {
                                    changingDay = date
                                    scope.launch {
                                        try {
                                            repository.setProgress(habit.id, date, habit.dailyGoal, true)
                                            selectedCheckInDay = null
                                        } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                            throw cancelled
                                        } catch (_: Exception) {
                                            checkInError = true
                                        } finally {
                                            changingDay = null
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
            if (showNewNote) {
                val lastDay = if (month == YearMonth.from(today)) today.dayOfMonth else month.lengthOfMonth()
                WindowDialog(show = true, title = "新建日志", onDismissRequest = { if (!savingNote) showNewNote = false }) {
                    Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("日期", style = MiuixTheme.textStyles.body2, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        NumberPicker(value = noteDay.coerceIn(1, lastDay), onValueChange = { noteDay = it }, range = 1..lastDay,
                            label = { "${month.monthValue}月${it}日" }, modifier = Modifier.fillMaxWidth())
                        TextField(value = noteText, onValueChange = { noteText = it; noteError = false },
                            label = "写下这一天的记录", useLabelAsPlaceholder = true, modifier = Modifier.fillMaxWidth(), minLines = 2)
                        if (noteError) Text("保存失败，请重试", color = MiuixTheme.colorScheme.error)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TextButton("取消", enabled = !savingNote, onClick = { showNewNote = false }, modifier = Modifier.weight(1f))
                            TextButton("保存", enabled = !savingNote && noteText.isNotBlank(), onClick = {
                                savingNote = true
                                scope.launch {
                                    try {
                                        repository.saveNote(HabitNote(habitId = habit.id, date = month.atDay(noteDay.coerceIn(1, lastDay)), text = noteText.trim()))
                                        showNewNote = false
                                    } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                        throw cancelled
                                    } catch (_: Exception) {
                                        noteError = true
                                    } finally {
                                        savingNote = false
                                    }
                                }
                            }, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                        }
                    }
                }
            }
            if (confirmDelete) {
                WindowDialog(show = true, title = "删除习惯？", summary = "删除后将不再显示该习惯。", onDismissRequest = { confirmDelete = false }) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton("取消", onClick = { confirmDelete = false }, modifier = Modifier.weight(1f))
                        TextButton("删除", onClick = { scope.launch { repository.delete(habit.id); onHabitReminderChanged(habit.id); confirmDelete = false; onBack() } }, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                    }
                }
            }
        } else if (habits != null) {
            Text("找不到此习惯", Modifier.padding(padding).padding(horizontal = 24.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        }
    }
}

private fun detailMonthTitle(month: YearMonth, today: LocalDate): String =
    if (month.year == today.year) "${month.monthValue}月" else "${month.monthValue}月 ${month.year}"

@Composable
private fun DetailMonthGrid(
    month: YearMonth,
    today: LocalDate,
    startDate: LocalDate,
    completedDates: Set<LocalDate>,
    changingDay: LocalDate?,
    onSelectDay: (LocalDate) -> Unit,
) {
    val firstCell = month.atDay(1).minusDays((month.atDay(1).dayOfWeek.value % 7).toLong())
    val colors = MiuixTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        repeat(6) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) day@{ weekday ->
                    val date = firstCell.plusDays((week * 7 + weekday).toLong())
                    val completed = date in completedDates
                    val inMonth = YearMonth.from(date) == month
                    val eligible = inMonth && date >= startDate && date <= today
                    if (!inMonth) {
                        Box(Modifier.weight(1f).aspectRatio(1f))
                        return@day
                    }
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp).clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                !eligible -> Color.Transparent
                                completed -> colors.primary
                                else -> colors.secondaryContainer
                            },
                        )
                        .clickable(enabled = eligible && changingDay == null, onClickLabel = "选择完成状态", onClick = { onSelectDay(date) })
                        .semantics {
                            val status = when {
                                date < startDate -> "，尚未开始"
                                date > today -> "，未来日期"
                                completed -> "，已完成"
                                else -> "，未完成"
                            }
                            contentDescription = "${date.year}年${date.monthValue}月${date.dayOfMonth}日$status"
                        },
                        contentAlignment = Alignment.Center) {
                        Text(date.dayOfMonth.toString(), textAlign = TextAlign.Center,
                            color = if (eligible && completed) colors.onPrimary else if (!eligible) colors.disabledOnSurface else colors.onSurface)
                    }
                }
            }
        }
    }
}
@Composable
private fun HabitDetailStats(habit: Habit, logs: List<HabitLog>, month: YearMonth, today: LocalDate) {
    val completed = logs.filter { it.completed }.map { it.date }.toSet()
    val monthly = completed.count { YearMonth.from(it) == month }
    val monthEnd = minOf(month.atEndOfMonth(), today)
    val monthStart = maxOf(month.atDay(1), habit.startDate)
    val scheduledDays = if (monthEnd < monthStart) emptyList() else generateSequence(monthStart) { it.plusDays(1) }
        .takeWhile { it <= monthEnd }.filter { habit.isScheduledOn(it) }.toList()
    val expected = if (habit.frequency == HabitFrequency.WEEKLY) {
        scheduledDays.groupBy { it.minusDays((it.dayOfWeek.value - 1).toLong()) }
            .values.sumOf { minOf(it.size, habit.weeklyTarget) }
    } else scheduledDays.size
    val rate = if (expected == 0) 0 else (monthly * 100 / expected).coerceAtMost(100)
    val streak = calculateStreak(habit, logs, today)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("打卡数据", style = MiuixTheme.textStyles.title3)
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailStat("月打卡", "$monthly", "天", Modifier.weight(1f))
                DetailStat("总打卡", "${completed.size}", "天", Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DetailStat("月完成率", "$rate", "%", Modifier.weight(1f))
                DetailStat("当前连续", "$streak", "天", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DetailStat(title: String, value: String, unit: String, modifier: Modifier) {
    Column(modifier.fillMaxHeight().background(MiuixTheme.colorScheme.secondaryContainer, RoundedCornerShape(12.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, style = MiuixTheme.textStyles.body2)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, modifier = Modifier.alignByBaseline(), style = MiuixTheme.textStyles.title2)
            Text(" $unit", modifier = Modifier.alignByBaseline(), style = MiuixTheme.textStyles.body2)
        }
    }
}
