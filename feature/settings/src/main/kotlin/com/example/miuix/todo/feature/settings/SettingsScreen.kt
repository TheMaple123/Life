package com.example.miuix.todo.feature.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.domain.AppSettingsRepository
import com.example.miuix.todo.core.designsystem.BackNavigationButton
import com.example.miuix.todo.core.designsystem.TodoTopAppBar
import com.example.miuix.todo.core.model.AppThemeMode
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

@Composable
fun SettingsScreen(
    repository: AppSettingsRepository,
    notificationsGranted: Boolean,
    exactAlarmsGranted: Boolean,
    onRequestNotifications: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit = {},
) {
    val settings by repository.settings.collectAsStateWithLifecycle(com.example.miuix.todo.core.model.AppSettings())
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    Scaffold(topBar = {
        TodoTopAppBar(
            title = "设置",
            navigationIcon = { BackNavigationButton(onBack) },
            scrollBehavior = scrollBehavior,
            startsWithSectionTitle = true,
        )
    }) { padding ->
        LazyColumn(contentPadding = padding, modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)) {
            item {
                SmallTitle("外观")
                Card(modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
                    OverlayDropdownPreference(
                        title = "主题模式",
                        items = listOf("跟随系统", "浅色", "深色"),
                        selectedIndex = settings.themeMode.ordinal,
                        onSelectedIndexChange = { index ->
                            scope.launch { repository.setThemeMode(AppThemeMode.entries[index]) }
                        },
                    )
                    SwitchPreference(
                        title = "动态配色",
                        summary = "跟随系统壁纸生成应用颜色",
                        checked = settings.dynamicColor,
                        onCheckedChange = { enabled -> scope.launch { repository.setDynamicColor(enabled) } },
                    )
                }
            }
            item {
                SmallTitle("提醒")
                Card(modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
                    ArrowPreference(
                        title = "通知权限",
                        summary = if (notificationsGranted) "已允许" else "需要允许通知才能接收任务提醒",
                        onClick = onRequestNotifications,
                    )
                    ArrowPreference(
                        title = "精确闹钟",
                        summary = if (exactAlarmsGranted) "已允许" else "未允许时将使用系统可用的非精确提醒",
                        onClick = onOpenExactAlarmSettings,
                    )
                }
            }
            item {
                SmallTitle("其他")
                Card(modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp)) {
                    ArrowPreference(title = "关于", summary = "Miuix Todo 0.1.0", onClick = onOpenAbout)
                }
            }
        }
    }
}
