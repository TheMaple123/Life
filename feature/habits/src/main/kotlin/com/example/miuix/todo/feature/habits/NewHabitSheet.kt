package com.example.miuix.todo.feature.habits

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.miuix.todo.core.model.Habit
import com.example.miuix.todo.core.model.HabitFrequency
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.NumberPicker
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

private val Frequencies = listOf("按天", "按周", "按时间间隔")
private val Weekdays = listOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")
private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm")
private enum class HabitOption { WEEKLY, INTERVAL, START, DURATION, REMINDER }

@Composable
internal fun NewHabitSheet(
    show: Boolean,
    onDismiss: () -> Unit,
    onDismissFinished: () -> Unit,
    onSave: suspend (Habit) -> Unit,
) {
    HabitEditor(null, show, onSave, onDismiss) { saving, fields, saveButton ->
        OverlayBottomSheet(
            show = show,
            title = "新建习惯",
            backgroundColor = MiuixTheme.colorScheme.surface,
            startAction = {
                IconButton(onClick = onDismiss, enabled = show && !saving, minWidth = 48.dp, minHeight = 48.dp) {
                    Icon(MiuixIcons.Close, contentDescription = "取消")
                }
            },
            allowDismiss = !saving,
            onDismissRequest = onDismiss,
            onDismissFinished = onDismissFinished,
        ) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp)) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
                    fields()
                }
                Box(Modifier.padding(bottom = 12.dp)) { saveButton() }
            }
        }
    }
}

@Composable
internal fun HabitSettingsEditor(habit: Habit, onSave: suspend (Habit) -> Unit) {
    var expanded by rememberSaveable(habit.id) { mutableStateOf(false) }
    val collapse = { expanded = false }
    val header: @Composable (Boolean) -> Unit = { enabled ->
        Card(Modifier.fillMaxWidth()) {
            HabitOptionRow("习惯设置", expanded = expanded, inline = true, enabled = enabled) { expanded = !expanded }
        }
    }
    if (expanded) {
        HabitEditor(habit, true, onSave, collapse) { saving, fields, saveButton ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                header(!saving)
                fields()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton("取消", enabled = !saving, onClick = collapse, modifier = Modifier.weight(1f))
                    Box(Modifier.weight(1f)) { saveButton() }
                }
            }
        }
    } else {
        header(true)
    }
}

@Composable
private fun HabitEditor(
    initialHabit: Habit?,
    enabled: Boolean,
    onSave: suspend (Habit) -> Unit,
    onSaved: () -> Unit,
    content: @Composable (Boolean, @Composable () -> Unit, @Composable () -> Unit) -> Unit,
) {
    val today = LocalDate.now()
    val stateKey = initialHabit?.id ?: "new"
    var name by rememberSaveable(stateKey) { mutableStateOf(initialHabit?.title.orEmpty()) }
    var frequency by rememberSaveable(stateKey) { mutableStateOf(initialHabit?.frequency ?: HabitFrequency.DAYS) }
    var weekdays by rememberSaveable(stateKey) {
        mutableIntStateOf(initialHabit?.weekdays?.toHabitWeekdayMask() ?: 0b1111111)
    }
    var weeklyTarget by rememberSaveable(stateKey) { mutableIntStateOf(initialHabit?.weeklyTarget ?: 3) }
    var intervalDays by rememberSaveable(stateKey) { mutableIntStateOf(initialHabit?.intervalDays ?: 2) }
    var startDay by rememberSaveable(stateKey) {
        mutableLongStateOf((initialHabit?.startDate ?: today).toEpochDay())
    }
    var durationDays by rememberSaveable(stateKey) { mutableStateOf(initialHabit?.durationDays) }
    var reminderMinutes by rememberSaveable(stateKey) {
        mutableStateOf(
            initialHabit?.reminderTimes
                ?.map { it.hour * 60 + it.minute }
                ?.sorted()
                ?.toIntArray()
                ?: intArrayOf(),
        )
    }
    var option by rememberSaveable { mutableStateOf<HabitOption?>(null) }
    var saving by remember { mutableStateOf(false) }
    var saveFailed by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val start = LocalDate.ofEpochDay(startDay)
    val colors = MiuixTheme.colorScheme

    val inline = initialHabit != null
    val dismiss = { option = null }
    fun toggle(which: HabitOption) {
        option = if (inline && option == which) null else which
    }
    val panel: @Composable (HabitOption) -> Unit = { which ->
        when (which) {
            HabitOption.WEEKLY -> HabitNumberPanel("每周频率", weeklyTarget.coerceIn(1, 6), 1..6, "每周", inline, dismiss) { weeklyTarget = it }
            HabitOption.INTERVAL -> HabitNumberPanel("时间间隔", intervalDays.coerceIn(2, 365), 2..365, "每", inline, dismiss) { intervalDays = it }
            HabitOption.DURATION -> HabitDurationPanel(durationDays, inline, dismiss) { durationDays = it }
            HabitOption.START -> HabitDatePickerPanel(start, inline, dismiss) {
                startDay = it.toEpochDay()
                dismiss()
            }
            HabitOption.REMINDER -> HabitReminderPanel(reminderMinutes, inline, dismiss) { reminderMinutes = it }
        }
    }
    val optionRow: @Composable (HabitOption, String, String) -> Unit = { which, title, value ->
        HabitOptionRow(title, value, inline, expanded = inline && option == which) { toggle(which) }
        if (inline && option == which) panel(which)
    }
    val fields: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextField(
                value = name,
                onValueChange = { name = it },
                label = "习惯名称",
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Card(Modifier.fillMaxWidth()) {
                OverlayDropdownPreference(
                    title = "频率",
                    items = Frequencies,
                    selectedIndex = frequency.ordinal,
                    onSelectedIndexChange = {
                        if (option == HabitOption.WEEKLY || option == HabitOption.INTERVAL) dismiss()
                        frequency = HabitFrequency.entries[it]
                    },
                )
                when (frequency) {
                    HabitFrequency.DAYS -> {
                        val selectedWeekdays = Weekdays.indices.filter { weekdays and (1 shl it) != 0 }
                        val weekdaysSummary = when (selectedWeekdays.size) {
                            0 -> "请选择星期"
                            Weekdays.size -> "每天"
                            else -> selectedWeekdays.joinToString("、") { Weekdays[it] }
                        }
                        OverlayDropdownPreference(
                            title = "每周几",
                            summary = weekdaysSummary,
                            showValue = false,
                            collapseOnSelection = false,
                            entry = DropdownEntry(
                                Weekdays.mapIndexed { index, label ->
                                    DropdownItem(
                                        text = label,
                                        selected = weekdays and (1 shl index) != 0,
                                        onClick = { weekdays = weekdays xor (1 shl index) },
                                    )
                                },
                            ),
                        )
                    }
                    HabitFrequency.WEEKLY -> optionRow(HabitOption.WEEKLY, "每周频率", "每周 $weeklyTarget 天")
                    HabitFrequency.INTERVAL -> optionRow(HabitOption.INTERVAL, "时间间隔", "每 $intervalDays 天")
                }
            }
            Card(Modifier.fillMaxWidth()) {
                val startLabel = start.format(DateTimeFormatter.ofPattern(if (start.year == today.year) "M月d日" else "yyyy年M月d日"))
                optionRow(HabitOption.START, "开始日期", startLabel)
                optionRow(HabitOption.DURATION, "坚持天数", durationDays.summary())
            }
            Card(Modifier.fillMaxWidth()) {
                val reminderSummary = reminderMinutes.takeIf { it.isNotEmpty() }?.sorted()
                    ?.joinToString("、") { LocalTime.ofSecondOfDay(it * 60L).format(TimeFormat) } ?: "未设置"
                if (inline) {
                    optionRow(HabitOption.REMINDER, "提醒", reminderSummary)
                } else {
                    ArrowPreference(title = "提醒", summary = reminderSummary, onClick = { toggle(HabitOption.REMINDER) })
                }
            }
            if (saveFailed) Text("保存失败，请重试", color = colors.error)
        }
    }
    val saveButton: @Composable () -> Unit = {
        TextButton(
            text = "保存",
            enabled = enabled && !saving && name.isNotBlank() && (frequency != HabitFrequency.DAYS || weekdays != 0),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.textButtonColorsPrimary(),
            onClick = {
                if (saving) return@TextButton
                val habit = (initialHabit ?: Habit(title = name.trim())).copy(
                    title = name.trim(),
                    weekdays = (0..6)
                        .filter { weekdays and (1 shl it) != 0 }
                        .map { if (it == 0) 7 else it }
                        .toSet(),
                    frequency = frequency,
                    weeklyTarget = weeklyTarget,
                    intervalDays = intervalDays,
                    startDate = start,
                    durationDays = durationDays,
                    reminderTimes = reminderMinutes.map { LocalTime.ofSecondOfDay(it * 60L) }.toSet(),
                )
                saveFailed = false
                saving = true
                scope.launch {
                    try {
                        onSave(habit)
                        onSaved()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        saveFailed = true
                    } finally {
                        saving = false
                    }
                }
            },
        )
    }
    content(saving, fields, saveButton)
    if (!inline) option?.let { panel(it) }
}

@Composable
private fun HabitOptionRow(
    title: String,
    value: String = "",
    inline: Boolean = false,
    expanded: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    BasicComponent(title = title, role = Role.Button, onClick = onClick.takeIf { enabled }, endActions = {
        if (value.isNotEmpty()) {
            Text(value, Modifier.align(Alignment.CenterVertically).padding(end = 6.dp), color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        }
        Icon(
            MiuixIcons.ChevronForward,
            if (inline) (if (expanded) "收起$title" else "展开$title") else null,
            Modifier.align(Alignment.CenterVertically).size(18.dp).rotate(if (expanded) 90f else 0f),
            tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
        )
    })
}

@Composable
internal fun HabitOptionPanel(title: String, inline: Boolean, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    if (inline) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 12.dp)) { content() }
    } else {
        WindowDialog(show = true, title = title, onDismissRequest = onDismiss) { content() }
    }
}

private fun Set<Int>.toHabitWeekdayMask(): Int =
    fold(0) { mask, day ->
        mask or (1 shl if (day == 7) 0 else day)
    }

private val HabitDurationPresets = listOf(7, 21, 30, 100, 365)
private const val CustomHabitDuration = -1

private fun Int?.summary(): String = when {
    this == null -> "永远"
    this in HabitDurationPresets -> "每周期 $this 天"
    else -> "自定义 · 每周期 $this 天"
}

@Composable
private fun HabitDurationPanel(
    initialDays: Int?,
    inline: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int?) -> Unit,
) {
    var selection by rememberSaveable {
        mutableIntStateOf(
            when {
                initialDays == null -> 0
                initialDays in HabitDurationPresets -> initialDays
                else -> CustomHabitDuration
            },
        )
    }
    var customDaysText by rememberSaveable {
        mutableStateOf((initialDays?.takeUnless { it in HabitDurationPresets }?.coerceIn(1, 999) ?: 30).toString())
    }
    val customDays = customDaysText.toIntOrNull()?.takeIf { it in 1..999 }

    HabitOptionPanel("坚持天数", inline, onDismiss) {
        val scrollState = rememberScrollState()
        val maxScroll = scrollState.maxValue
        LaunchedEffect(selection, maxScroll) {
            if (!inline && selection == CustomHabitDuration && maxScroll != Int.MAX_VALUE) {
                scrollState.animateScrollTo(maxScroll)
            }
        }
        Column(Modifier.fillMaxWidth()) {
            Column(
                if (inline) Modifier.fillMaxWidth() else Modifier.weight(1f, fill = false).heightIn(max = 440.dp).verticalScroll(scrollState),
            ) {
                Card(Modifier.fillMaxWidth()) {
                    RadioButtonPreference(
                        title = "永远",
                        selected = selection == 0,
                        onClick = { selection = 0 },
                    )
                    HabitDurationPresets.forEach { days ->
                        RadioButtonPreference(
                            title = "$days 天",
                            selected = selection == days,
                            onClick = { selection = days },
                        )
                    }
                    RadioButtonPreference(
                        title = "自定义",
                        selected = selection == CustomHabitDuration,
                        onClick = { selection = CustomHabitDuration },
                    )
                    if (selection == CustomHabitDuration) {
                        val showError = customDaysText.isNotEmpty() && customDays == null
                        val errorColor = MiuixTheme.colorScheme.error
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            TextField(
                                value = customDaysText,
                                onValueChange = { text ->
                                    if (text.all { it in '0'..'9' }) customDaysText = text
                                },
                                label = "周期天数（1–999 天）",
                                useLabelAsPlaceholder = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = if (showError) {
                                    TextFieldDefaults.textFieldColors(labelColor = errorColor, borderColor = errorColor)
                                } else {
                                    TextFieldDefaults.textFieldColors()
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                            )
                            if (showError) {
                                Text("请输入 1–999 天", color = errorColor, style = MiuixTheme.textStyles.body2)
                            }
                        }
                    }
                }
            }
            HabitDialogActions(
                onDismiss = onDismiss,
                confirmEnabled = selection != CustomHabitDuration || customDays != null,
            ) {
                onConfirm(
                    when (selection) {
                        0 -> null
                        CustomHabitDuration -> customDays
                        else -> selection
                    },
                )
            }
        }
    }
}

@Composable
private fun HabitNumberPanel(
    title: String,
    initial: Int,
    range: IntRange,
    prefix: String,
    inline: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var value by rememberSaveable { mutableIntStateOf(initial) }
    HabitOptionPanel(title, inline, onDismiss) {
        val textStyle = MiuixTheme.textStyles.title1
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier.fillMaxWidth(0.72f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(prefix, Modifier.weight(1f), style = textStyle, textAlign = TextAlign.Center)
                NumberPicker(
                    value = value,
                    onValueChange = { value = it },
                    range = range,
                    modifier = Modifier.weight(1f),
                    textStyle = textStyle,
                )
                Text("天", Modifier.weight(1f), style = textStyle, textAlign = TextAlign.Center)
            }
        }
        HabitDialogActions(onDismiss) { onConfirm(value) }
    }
}

@Composable
private fun HabitReminderPanel(
    reminderMinutes: IntArray,
    inline: Boolean,
    onDismiss: () -> Unit,
    onReminderMinutesChange: (IntArray) -> Unit,
) {
    var editingReminder by rememberSaveable { mutableIntStateOf(-1) }
    var addingReminder by rememberSaveable { mutableStateOf(false) }
    var hour by rememberSaveable { mutableIntStateOf(9) }
    var minute by rememberSaveable { mutableIntStateOf(0) }

    fun edit(minutes: Int?, adding: Boolean) {
        addingReminder = adding
        editingReminder = minutes ?: -1
        hour = (minutes ?: 9 * 60) / 60
        minute = (minutes ?: 9 * 60) % 60
    }

    HabitOptionPanel("提醒时间", inline, onDismiss) {
        if (addingReminder || editingReminder >= 0) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                NumberPicker(value = hour, onValueChange = { hour = it }, range = 0..23, label = ::twoDigits, wrapAround = true, modifier = Modifier.weight(1f))
                Text(":")
                NumberPicker(value = minute, onValueChange = { minute = it }, range = 0..59, label = ::twoDigits, wrapAround = true, modifier = Modifier.weight(1f))
            }
            if (!addingReminder) {
                TextButton(
                    "删除提醒",
                    onClick = {
                        onReminderMinutesChange(reminderMinutes.filter { it != editingReminder }.toIntArray())
                        edit(null, adding = false)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(
                    "返回",
                    onClick = { edit(null, adding = false) },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    "确定",
                    onClick = {
                        val selected = hour * 60 + minute
                        val updated = reminderMinutes.filter { addingReminder || it != editingReminder } + selected
                        onReminderMinutesChange(updated.distinct().sorted().toIntArray())
                        edit(null, adding = false)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        } else {
            Column(
                if (inline) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
            ) {
                Card(Modifier.fillMaxWidth()) {
                    if (reminderMinutes.isEmpty()) {
                        Text(
                            "还没有提醒",
                            Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                    reminderMinutes.sorted().forEach { minutes ->
                        BasicComponent(
                            title = LocalTime.ofSecondOfDay(minutes * 60L).format(TimeFormat),
                            role = Role.Button,
                            onClick = { edit(minutes, adding = false) },
                            endActions = {
                                Icon(
                                    MiuixIcons.ChevronForward,
                                    contentDescription = "编辑提醒",
                                    modifier = Modifier.align(Alignment.CenterVertically).size(18.dp),
                                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                                )
                            },
                        )
                    }
                    BasicComponent(
                        title = "添加提醒",
                        role = Role.Button,
                        onClick = { edit(null, adding = true) },
                        startAction = { Icon(MiuixIcons.Add, contentDescription = null, tint = MiuixTheme.colorScheme.primary) },
                    )
                }
            }
            TextButton(
                "完成",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }
}

@Composable
private fun HabitDialogActions(onDismiss: () -> Unit, confirmEnabled: Boolean = true, onConfirm: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton("取消", onClick = onDismiss, modifier = Modifier.weight(1f))
        TextButton(
            "确定",
            onClick = { onConfirm(); onDismiss() },
            enabled = confirmEnabled,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.textButtonColorsPrimary(),
        )
    }
}

private fun twoDigits(value: Int): String = value.toString().padStart(2, '0')
