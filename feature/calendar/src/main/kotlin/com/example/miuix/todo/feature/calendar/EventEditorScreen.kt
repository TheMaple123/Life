package com.example.miuix.todo.feature.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.designsystem.BackNavigationButton
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import com.example.miuix.todo.core.model.CalendarEvent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.SwitchPreference
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
fun EventEditorScreen(
    repository: TaskRepository,
    eventId: String?,
    initialEpochDay: Long?,
    onDone: () -> Unit,
) {
    val existing by (eventId?.let(repository::observeEvent) ?: kotlinx.coroutines.flow.flowOf(null))
        .collectAsStateWithLifecycle(initialValue = null)
    var title by rememberSaveable(eventId) { mutableStateOf("") }
    var dateText by rememberSaveable(eventId) { mutableStateOf(initialEpochDay?.let { LocalDate.ofEpochDay(it).toString() } ?: LocalDate.now().toString()) }
    var allDay by rememberSaveable(eventId) { mutableStateOf(true) }
    var initialized by rememberSaveable(eventId) { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(existing?.id) {
        val event = existing ?: return@LaunchedEffect
        if (initialized) return@LaunchedEffect
        title = event.title
        dateText = event.date.toString()
        allDay = event.allDay
        initialized = true
    }
    Scaffold(
        topBar = {
            TodoTopAppBar(
                title = if (eventId == null) "新建事件" else "编辑事件",
                navigationIcon = { BackNavigationButton(onDone) },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextField(title, { title = it }, label = "事件标题", singleLine = true, modifier = Modifier.fillMaxWidth())
            TextField(dateText, { dateText = it }, label = "日期（YYYY-MM-DD）", singleLine = true, modifier = Modifier.fillMaxWidth())
            Card(modifier = Modifier.fillMaxWidth()) {
                SwitchPreference(title = "全天事件", checked = allDay, onCheckedChange = { allDay = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                if (existing != null) TextButton("删除", { showDelete = true }, modifier = Modifier.weight(1f))
                TextButton("取消", onDone, modifier = Modifier.weight(1f))
                TextButton("保存", {
                    val date = runCatching { LocalDate.parse(dateText.trim()) }.getOrNull() ?: return@TextButton
                    val event = existing?.copy(title = title.trim(), date = date, allDay = allDay)
                        ?: CalendarEvent(title = title.trim(), date = date, allDay = allDay)
                    scope.launch {
                        if (existing == null) repository.createEvent(event) else repository.updateEvent(event)
                        onDone()
                    }
                }, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
            }
        }
    }
    if (showDelete && existing != null) Dialog(onDismissRequest = { showDelete = false }) {
        Card(modifier = Modifier.padding(24.dp)) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("删除事件？")
                Text("此操作不可撤销。")
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton("取消", { showDelete = false }, modifier = Modifier.weight(1f))
                    TextButton("删除", {
                        scope.launch {
                            repository.deleteEvent(existing!!.id)
                            showDelete = false
                            onDone()
                        }
                    }, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                }
            }
        }
    }
}
