package com.example.miuix.todo.feature.calendar

import android.icu.util.Calendar
import android.icu.util.ChineseCalendar
import android.icu.util.TimeZone
import com.example.miuix.todo.core.domain.OccurrenceCalculator
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.model.CalendarEvent
import com.example.miuix.todo.core.model.Task
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

private val FirstMonth = YearMonth.of(1900, 1)
private val LastMonth = YearMonth.of(2100, 12)
private val FirstWeek = FirstMonth.atDay(1).monday()
private val LastWeek = LastMonth.atEndOfMonth().monday()
private val MonthPages = ChronoUnit.MONTHS.between(FirstMonth, LastMonth).toInt() + 1
private val WeekPages = ChronoUnit.WEEKS.between(FirstWeek, LastWeek).toInt() + 1

internal fun calendarPageCount(expanded: Boolean): Int = if (expanded) MonthPages else WeekPages

internal fun calendarPage(date: LocalDate, expanded: Boolean): Int {
    val page = if (expanded) ChronoUnit.MONTHS.between(FirstMonth, YearMonth.from(date))
    else ChronoUnit.WEEKS.between(FirstWeek, date.monday())
    return page.coerceIn(0, (calendarPageCount(expanded) - 1).toLong()).toInt()
}

internal fun dateOnPage(page: Int, expanded: Boolean, anchor: LocalDate): LocalDate =
    if (expanded) FirstMonth.plusMonths(page.toLong()).let { it.atDay(anchor.dayOfMonth.coerceAtMost(it.lengthOfMonth())) }
    else weekStart(page).plusDays((anchor.dayOfWeek.value - 1).toLong())

internal fun calendarWeeks(page: Int, expanded: Boolean): List<List<LocalDate?>> {
    if (!expanded) {
        val monday = weekStart(page)
        return listOf(List(7) { monday.plusDays(it.toLong()) })
    }
    val month = FirstMonth.plusMonths(page.toLong())
    val first = month.atDay(1)
    val leading = first.dayOfWeek.value - 1
    val rowCount = (leading + month.lengthOfMonth() + 6) / 7
    return List(rowCount) { row ->
        List(7) { column ->
            val day = row * 7 + column - leading + 1
            if (day in 1..month.lengthOfMonth()) month.atDay(day) else null
        }
    }
}

internal fun observeCalendarEvents(repository: TaskRepository, page: Int, expanded: Boolean): Flow<List<CalendarEvent>> {
    val months = ((page - 1).coerceAtLeast(0)..(page + 1).coerceAtMost(calendarPageCount(expanded) - 1))
        .flatMap { index ->
            if (expanded) {
                listOf(FirstMonth.plusMonths(index.toLong()))
            } else {
                val start = weekStart(index)
                listOf(YearMonth.from(start), YearMonth.from(start.plusDays(6)))
            }
        }
        .distinct()
    return combine(months.map { repository.observeEvents(it.atDay(1)) }) { values -> values.flatMap { it } }
}

internal class CalendarTasks(tasks: List<Task>) {
    private val datedTasks = tasks.filter { it.parentId == null && !it.isRecord && it.dueDate != null }
    private val byDate = datedTasks.groupBy { it.dueDate }
    private val recurring = datedTasks.filter { it.repeatRule == "DAILY" || it.repeatRule == "WEEKLY" }

    fun hasOn(date: LocalDate): Boolean =
        date in byDate || recurring.any { OccurrenceCalculator.occursOn(it, date) }

    fun on(date: LocalDate): List<Task> =
        byDate[date].orEmpty() + recurring.filter { it.dueDate != date && OccurrenceCalculator.occursOn(it, date) }
}

internal fun LocalDate.displayDate(): String = "${year}年${monthValue}月${dayOfMonth}日"

private fun LocalDate.monday(): LocalDate = minusDays((dayOfWeek.value - 1).toLong())
private fun weekStart(page: Int): LocalDate = FirstWeek.plusWeeks(page.toLong())

internal data class LunarDate(val day: Int, val month: String, val yearLabel: String) {
    val caption get() = if (day == 1) month else LunarDays[day - 1]
    val fullDate get() = month + LunarDays[day - 1]
}

internal fun lunarDates(dates: List<LocalDate>): Map<LocalDate, LunarDate> {
    val calendar = ChineseCalendar(TimeZone.getTimeZone("Asia/Shanghai"))
    return dates.associateWith { date ->
        // UTC midnight is already the same civil day in Shanghai.
        calendar.timeInMillis = date.toEpochDay() * 86_400_000
        val month = LunarMonths[calendar.get(Calendar.MONTH)]
        val year = calendar.get(Calendar.YEAR) - 1
        LunarDate(
            calendar.get(Calendar.DAY_OF_MONTH),
            (if (calendar.get(Calendar.IS_LEAP_MONTH) == 1) "闰" else "") + month + "月",
            "${Stems[year % 10]}${Branches[year % 12]}${Zodiac[year % 12]}年",
        )
    }
}

private val LunarMonths = listOf("正", "二", "三", "四", "五", "六", "七", "八", "九", "十", "十一", "腊")
private val LunarDays = listOf(
    "初一", "初二", "初三", "初四", "初五", "初六", "初七", "初八", "初九", "初十",
    "十一", "十二", "十三", "十四", "十五", "十六", "十七", "十八", "十九", "二十",
    "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七", "廿八", "廿九", "三十",
)
private const val Stems = "甲乙丙丁戊己庚辛壬癸"
private const val Branches = "子丑寅卯辰巳午未申酉戌亥"
private const val Zodiac = "鼠牛虎兔龙蛇马羊猴鸡狗猪"
