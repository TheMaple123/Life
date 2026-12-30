package com.example.miuix.todo.feature.editor

import android.icu.util.Calendar
import android.icu.util.ChineseCalendar
import android.icu.util.TimeZone
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Alarm
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Stopwatch
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.WindowDropdownPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

private val WeekdayNames = listOf("日", "一", "二", "三", "四", "五", "六")
private val FirstPickerMonth = YearMonth.of(1900, 1)
private const val PickerMonthPages = (2100 - 1900 + 1) * 12
private val LunarMonthNames = listOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "十一", "腊")
private val LunarDayNames = listOf(
    "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
    "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
    "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十",
)

/** State stays with the editor; this component only owns month navigation and transient dialogs. */
@Composable
internal fun TaskSchedulePicker(
    date: LocalDate?,
    time: LocalTime?,
    reminderTime: LocalTime?,
    repeatIndex: Int,
    onDateChange: (LocalDate?) -> Unit,
    onTimeChange: (LocalTime?) -> Unit,
    onReminderTimeChange: (LocalTime?) -> Unit,
    onRepeatChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    inDialog: Boolean = false,
) {
    val today = LocalDate.now()
    val pager = rememberPagerState(
        initialPage = pickerMonthPage(date ?: today),
        pageCount = { PickerMonthPages },
    )
    val scope = rememberCoroutineScope()
    val month = FirstPickerMonth.plusMonths(pager.currentPage.toLong())
    var picker by rememberSaveable { mutableStateOf<TimePickerTarget?>(null) }

    LaunchedEffect(date) {
        val page = date?.let(::pickerMonthPage) ?: return@LaunchedEffect
        if (page != pager.currentPage) pager.scrollToPage(page)
    }

    fun stepMonth(offset: Int) {
        val target = (pager.settledPage + offset).coerceIn(0, pager.pageCount - 1)
        if (abs(target - pager.currentPage) <= 1) scope.launch { pager.animateScrollToPage(target) }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (month.year == today.year) "${month.monthValue}月" else "${month.monthValue}月 ${month.year}",
                style = MiuixTheme.textStyles.title3,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { stepMonth(-1) }, enabled = pager.currentPage > 0, minWidth = 48.dp, minHeight = 48.dp) {
                Icon(MiuixIcons.ChevronBackward, contentDescription = "上个月")
            }
            IconButton(onClick = { stepMonth(1) }, enabled = pager.currentPage < pager.pageCount - 1, minWidth = 48.dp, minHeight = 48.dp) {
                Icon(MiuixIcons.ChevronForward, contentDescription = "下个月")
            }
        }
        Row(Modifier.fillMaxWidth()) {
            WeekdayNames.forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                    textAlign = TextAlign.Center,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.body2,
                )
            }
        }
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) { page ->
            ScheduleMonthGrid(FirstPickerMonth.plusMonths(page.toLong()), date, today, onDateChange)
        }
        Card(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            ScheduleRow("时间", time?.formatTime() ?: "无", MiuixIcons.Stopwatch) { picker = TimePickerTarget.DUE }
            ScheduleRow("提醒", reminderTime?.formatTime() ?: "无", MiuixIcons.Alarm) { picker = TimePickerTarget.REMINDER }
            if (inDialog) {
                WindowDropdownPreference(
                    title = "重复", items = listOf("无", "每天", "每周"), selectedIndex = repeatIndex.coerceIn(0, 2),
                    onSelectedIndexChange = onRepeatChange,
                    startAction = { Icon(MiuixIcons.Refresh, contentDescription = null, tint = MiuixTheme.colorScheme.onSurfaceVariantActions) },
                )
            } else {
                OverlayDropdownPreference(
                    title = "重复",
                    items = listOf("无", "每天", "每周"),
                    selectedIndex = repeatIndex.coerceIn(0, 2),
                    onSelectedIndexChange = onRepeatChange,
                    startAction = { Icon(MiuixIcons.Refresh, contentDescription = null, tint = MiuixTheme.colorScheme.onSurfaceVariantActions) },
                )
            }
        }
        if (date != null) {
            TextButton(
                text = "清除日期",
                onClick = { onDateChange(null) },
                modifier = Modifier.align(Alignment.End).padding(top = 8.dp),
            )
        }
    }

    val currentTarget = picker
    if (currentTarget != null) {
        val current = if (currentTarget == TimePickerTarget.DUE) time else reminderTime
        TimeWheelDialog(
            title = if (currentTarget == TimePickerTarget.DUE) "选择时间" else "选择提醒时间",
            initialTime = current ?: if (currentTarget == TimePickerTarget.REMINDER) LocalTime.of(9, 0) else LocalTime.now().withSecond(0).withNano(0),
            canClear = current != null,
            onDismiss = { picker = null },
            onClear = {
                if (currentTarget == TimePickerTarget.DUE) onTimeChange(null) else onReminderTimeChange(null)
                picker = null
            },
            onConfirm = {
                if (date == null) onDateChange(LocalDate.now())
                if (currentTarget == TimePickerTarget.DUE) onTimeChange(it) else onReminderTimeChange(it)
                picker = null
            },
        )
    }
}

private fun pickerMonthPage(date: LocalDate): Int =
    ChronoUnit.MONTHS.between(FirstPickerMonth, YearMonth.from(date)).coerceIn(0L, PickerMonthPages - 1L).toInt()

@Composable
private fun ScheduleMonthGrid(month: YearMonth, selectedDate: LocalDate?, today: LocalDate, onSelect: (LocalDate) -> Unit) {
    val leading = month.atDay(1).dayOfWeek.value % 7
    val days = month.lengthOfMonth()
    val weekCount = (leading + days + 6) / 7
    val lunar = remember(month) { monthLunarLabels(month) }
    Column(Modifier.fillMaxWidth()) {
        repeat(weekCount) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { weekday ->
                    val day = week * 7 + weekday - leading + 1
                    if (day in 1..days) {
                        val date = month.atDay(day)
                        CalendarDay(date, lunar[day - 1], date == selectedDate, date == today) { onSelect(date) }
                    } else Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.CalendarDay(date: LocalDate, lunar: String, selected: Boolean, today: Boolean, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val selectedModifier = if (selected) Modifier.background(colors.primary) else Modifier
    Column(
        modifier = Modifier.weight(1f).heightIn(min = 48.dp).padding(horizontal = 2.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(12.dp)).then(selectedModifier)
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "${date.year}年${date.monthValue}月${date.dayOfMonth}日，农历$lunar" + if (today) "，今天" else ""
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            date.dayOfMonth.toString(),
            modifier = Modifier.clearAndSetSemantics {},
            fontSize = 18.sp,
            lineHeight = 22.sp,
            fontWeight = if (today || selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) colors.onPrimary else if (today) colors.primary else colors.onSurface,
        )
        Text(
            lunar,
            modifier = Modifier.clearAndSetSemantics {},
            fontSize = 10.sp,
            lineHeight = 14.sp,
            maxLines = 1,
            color = if (selected) colors.onPrimary else colors.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun ScheduleRow(title: String, value: String, icon: ImageVector, onClick: () -> Unit) {
    BasicComponent(
        title = title,
        startAction = { Icon(icon, contentDescription = null, tint = MiuixTheme.colorScheme.onSurfaceVariantActions) },
        endActions = {
            Text(
                value,
                modifier = Modifier.align(Alignment.CenterVertically).padding(end = 6.dp),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
            Icon(
                MiuixIcons.ChevronForward,
                contentDescription = null,
                modifier = Modifier.align(Alignment.CenterVertically).size(18.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
            )
        },
        role = Role.Button,
        onClick = onClick,
    )
}

private enum class TimePickerTarget { DUE, REMINDER }

@Composable
private fun TimeWheelDialog(
    title: String,
    initialTime: LocalTime,
    canClear: Boolean,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
) {
    var hour by rememberSaveable { mutableIntStateOf(initialTime.hour) }
    var minute by rememberSaveable { mutableIntStateOf(initialTime.minute) }
    WindowDialog(show = true, title = title, onDismissRequest = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                NumberPicker(
                    value = hour,
                    onValueChange = { hour = it },
                    range = 0..23,
                    label = { it.toString().padStart(2, '0') },
                    wrapAround = true,
                    modifier = Modifier.weight(1f).semantics { contentDescription = "小时，$hour" },
                )
                Text(":", style = MiuixTheme.textStyles.title2)
                NumberPicker(
                    value = minute,
                    onValueChange = { minute = it },
                    range = 0..59,
                    label = { it.toString().padStart(2, '0') },
                    wrapAround = true,
                    modifier = Modifier.weight(1f).semantics { contentDescription = "分钟，$minute" },
                )
            }
            if (canClear) TextButton("清除", onClick = onClear, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton("取消", onClick = onDismiss, modifier = Modifier.weight(1f))
                TextButton(
                    "确定", onClick = { onConfirm(LocalTime.of(hour, minute)) }, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

private fun LocalTime.formatTime(): String = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

private fun monthLunarLabels(month: YearMonth): List<String> {
    val calendar = ChineseCalendar(TimeZone.getTimeZone("Asia/Shanghai"))
    return (1..month.lengthOfMonth()).map { day ->
        calendar.timeInMillis = month.atDay(day).toEpochDay() * 86_400_000
        val lunarDay = calendar.get(Calendar.DAY_OF_MONTH)
        if (lunarDay == 1) {
            (if (calendar.get(Calendar.IS_LEAP_MONTH) == 1) "闰" else "") + LunarMonthNames[calendar.get(Calendar.MONTH)] + "月"
        } else LunarDayNames[lunarDay - 1]
    }
}
