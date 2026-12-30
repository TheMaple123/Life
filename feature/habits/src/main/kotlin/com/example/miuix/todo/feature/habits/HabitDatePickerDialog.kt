package com.example.miuix.todo.feature.habits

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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

private val FirstHabitPickerMonth = YearMonth.of(1900, 1)
private const val HabitPickerMonthCount = (2100 - 1900 + 1) * 12
private val HabitPickerWeekdays = listOf("日", "一", "二", "三", "四", "五", "六")
private val HabitLunarMonthNames = listOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "十一", "腊")
private val HabitLunarDayNames = listOf(
    "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
    "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
    "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十",
)

@Composable
internal fun HabitDatePickerPanel(
    initial: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    var selectedEpochDay by rememberSaveable { mutableLongStateOf(initial.toEpochDay()) }
    val selectedDate = LocalDate.ofEpochDay(selectedEpochDay)
    val today = LocalDate.now()
    val pager = rememberPagerState(
        initialPage = habitPickerPage(initial),
        pageCount = { HabitPickerMonthCount },
    )
    val scope = rememberCoroutineScope()
    val month = FirstHabitPickerMonth.plusMonths(pager.currentPage.toLong())

    WindowDialog(show = true, title = "开始日期", onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 0.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (month.year == today.year) "${month.monthValue}月" else "${month.monthValue}月 ${month.year}",
                    style = MiuixTheme.textStyles.title3,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        val target = pager.settledPage - 1
                        if (target >= 0) scope.launch { pager.animateScrollToPage(target) }
                    },
                    enabled = pager.currentPage > 0,
                    minWidth = 48.dp,
                    minHeight = 48.dp,
                ) {
                    Icon(MiuixIcons.ChevronBackward, contentDescription = "上个月")
                }
                IconButton(
                    onClick = {
                        val target = pager.settledPage + 1
                        if (target < pager.pageCount) scope.launch { pager.animateScrollToPage(target) }
                    },
                    enabled = pager.currentPage < pager.pageCount - 1,
                    minWidth = 48.dp,
                    minHeight = 48.dp,
                ) {
                    Icon(MiuixIcons.ChevronForward, contentDescription = "下个月")
                }
            }
            Row(Modifier.fillMaxWidth()) {
                HabitPickerWeekdays.forEach { weekday ->
                    Text(
                        text = weekday,
                        modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                        textAlign = TextAlign.Center,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        style = MiuixTheme.textStyles.body2,
                    )
                }
            }
            HorizontalPager(
                state = pager,
                modifier = Modifier.fillMaxWidth().heightIn(min = 288.dp, max = 336.dp),
                verticalAlignment = Alignment.Top,
            ) { page ->
                HabitMonthGrid(
                    month = FirstHabitPickerMonth.plusMonths(page.toLong()),
                    selectedDate = selectedDate,
                    today = today,
                    onSelect = { selectedEpochDay = it.toEpochDay() },
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton("取消", onClick = onDismiss, modifier = Modifier.weight(1f))
                TextButton(
                    "确定",
                    onClick = { onConfirm(selectedDate) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

private fun habitPickerPage(date: LocalDate): Int =
    ChronoUnit.MONTHS.between(FirstHabitPickerMonth, YearMonth.from(date))
        .coerceIn(0, (HabitPickerMonthCount - 1).toLong())
        .toInt()

@Composable
private fun HabitMonthGrid(
    month: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    onSelect: (LocalDate) -> Unit,
) {
    val leading = month.atDay(1).dayOfWeek.value % 7
    val days = month.lengthOfMonth()
    val weekCount = (leading + days + 6) / 7
    val lunarLabels = remember(month) { habitMonthLunarLabels(month) }

    Column(Modifier.fillMaxWidth()) {
        repeat(weekCount) { week ->
            Row(Modifier.fillMaxWidth()) {
                repeat(7) { weekday ->
                    val day = week * 7 + weekday - leading + 1
                    if (day in 1..days) {
                        val date = month.atDay(day)
                        HabitCalendarDay(
                            date = date,
                            lunar = lunarLabels[day - 1],
                            selected = date == selectedDate,
                            today = date == today,
                            onClick = { onSelect(date) },
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.HabitCalendarDay(
    date: LocalDate,
    lunar: String,
    selected: Boolean,
    today: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val selectedModifier = if (selected) Modifier.background(colors.primary) else Modifier

    Column(
        modifier = Modifier.weight(1f).heightIn(min = 48.dp).padding(horizontal = 2.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(12.dp)).then(selectedModifier)
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "${date.year}年${date.monthValue}月${date.dayOfMonth}日，农历$lunar" +
                    if (today) "，今天" else ""
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            date.dayOfMonth.toString(),
            modifier = Modifier.clearAndSetSemantics {},
            fontSize = 18.sp,
            lineHeight = 22.sp,
            fontWeight = if (selected || today) FontWeight.SemiBold else FontWeight.Normal,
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

private fun habitMonthLunarLabels(month: YearMonth): List<String> {
    val calendar = ChineseCalendar(TimeZone.getTimeZone("Asia/Shanghai"))
    return (1..month.lengthOfMonth()).map { day ->
        calendar.timeInMillis = month.atDay(day).toEpochDay() * 86_400_000
        val lunarDay = calendar.get(Calendar.DAY_OF_MONTH)
        if (lunarDay == 1) {
            (if (calendar.get(Calendar.IS_LEAP_MONTH) == 1) "闰" else "") +
                HabitLunarMonthNames[calendar.get(Calendar.MONTH)] + "月"
        } else {
            HabitLunarDayNames[lunarDay - 1]
        }
    }
}
