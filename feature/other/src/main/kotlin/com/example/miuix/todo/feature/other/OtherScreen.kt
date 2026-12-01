package com.example.miuix.todo.feature.other

import com.example.miuix.todo.core.designsystem.TodoTopAppBar

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.preference.ArrowPreference

@Composable
fun OtherScreen(
    onOpenStats: () -> Unit,
    onOpenHabits: () -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    Scaffold(topBar = { TodoTopAppBar(title = "其他", scrollBehavior = scrollBehavior) }) { padding ->
        LazyColumn(contentPadding = padding, modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)) {
            item {
                SmallTitle("效率工具")
                Card(modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
                    ArrowPreference(
                        title = "统计报表",
                        summary = "查看任务完成率、逾期情况和最近趋势",
                        onClick = onOpenStats,
                    )
                    ArrowPreference(
                        title = "习惯",
                        summary = "管理每日习惯、连续天数和每周完成情况",
                        onClick = onOpenHabits,
                    )
                }
            }
        }
    }
}
