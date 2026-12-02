package com.example.miuix.todo

import android.graphics.Color
import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Settings as SettingsIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.example.miuix.todo.core.designsystem.TodoTheme
import com.example.miuix.todo.core.domain.TaskRepository
import com.example.miuix.todo.core.domain.ReminderScheduler
import com.example.miuix.todo.core.domain.AppSettingsRepository
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.miuix.todo.core.navigation.TodoRoute
import com.example.miuix.todo.core.model.AppSettings
import com.example.miuix.todo.core.model.Task
import com.example.miuix.todo.feature.calendar.CalendarScreen
import com.example.miuix.todo.feature.editor.TaskEditorScreen
import com.example.miuix.todo.feature.home.HomeScreen
import com.example.miuix.todo.feature.settings.SettingsScreen
import com.example.miuix.todo.feature.settings.AboutScreen
import com.example.miuix.todo.feature.stats.StatsScreen
import com.example.miuix.todo.feature.habits.HabitsScreen
import com.example.miuix.todo.feature.calendar.EventEditorScreen
import com.example.miuix.todo.feature.other.OtherScreen
import com.example.miuix.todo.feature.tasks.TasksScreen
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.flow.Flow

class MainActivity : ComponentActivity() {
    private val container get() = (application as TodoApplication).container
    private var notificationsGranted by mutableStateOf(false)
    private var exactAlarmsGranted by mutableStateOf(false)
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> notificationsGranted = granted }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        container.preloadHomeTasks()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        setContent {
            AppContainerHost(
                container = container,
                notificationsGranted = notificationsGranted,
                exactAlarmsGranted = exactAlarmsGranted,
                onRequestNotifications = {
                    if (android.os.Build.VERSION.SDK_INT >= 33) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onOpenExactAlarmSettings = {
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                },
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionState()
    }

    override fun reportFullyDrawn() {
        super.reportFullyDrawn()
        container.restoreRemindersAfterLaunch()
    }

    private fun refreshPermissionState() {
        notificationsGranted = android.os.Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        exactAlarmsGranted = getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }
}

@Composable
private fun AppContainerHost(
    container: AppContainer,
    notificationsGranted: Boolean,
    exactAlarmsGranted: Boolean,
    onRequestNotifications: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
) {
    val dependencies by produceState<UiDependencies?>(null, container) {
        value = container.prepareUi()
    }
    ReportDrawnWhen { dependencies != null }
    val ready = dependencies
    if (ready != null) {
        TodoApp(
            repository = ready.taskRepository,
            homeTasks = ready.homeTasks,
            habitRepository = ready.habitRepository,
            reminderScheduler = ready.reminderScheduler,
            settingsRepository = ready.settingsRepository,
            notificationsGranted = notificationsGranted,
            exactAlarmsGranted = exactAlarmsGranted,
            onRequestNotifications = onRequestNotifications,
            onOpenExactAlarmSettings = onOpenExactAlarmSettings,
        )
    } else {
        TodoTheme(AppSettings()) {
            Box(
                modifier = Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Text("正在加载…")
            }
        }
    }
}

private enum class MainDestination { HOME, TASKS, CALENDAR, OTHER, SETTINGS }

@Composable
private fun TodoApp(
    repository: TaskRepository,
    homeTasks: Flow<List<Task>>,
    habitRepository: com.example.miuix.todo.core.domain.HabitRepository,
    reminderScheduler: ReminderScheduler,
    settingsRepository: AppSettingsRepository,
    notificationsGranted: Boolean,
    exactAlarmsGranted: Boolean,
    onRequestNotifications: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
) {
    val backStack = rememberNavBackStack<TodoRoute>(TodoRoute.Main)
    val settings by settingsRepository.settings.collectAsStateWithLifecycle()
    TodoTheme(settings) {
        NavDisplay(
            backStack = backStack,
            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
            transition = NavTransitions.MiuixDefault,
        ) {
            entry<TodoRoute.Main> {
                MainShell(
                    repository = repository,
                    homeTasks = homeTasks,
                    reminderScheduler = reminderScheduler,
                    settingsRepository = settingsRepository,
                    notificationsGranted = notificationsGranted,
                    exactAlarmsGranted = exactAlarmsGranted,
                    onRequestNotifications = onRequestNotifications,
                    onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                    onOpenAbout = { backStack.add(TodoRoute.About) },
                    onCreateTask = { backStack.add(it) },
                    onEditTask = { id -> backStack.add(TodoRoute.EditTask(id = id)) },
                    onOpenStats = { backStack.add(TodoRoute.Stats) },
                    onOpenHabits = { backStack.add(TodoRoute.Habits) },
                    onEditEvent = { id -> backStack.add(TodoRoute.EditEvent(id = id)) },
                    onCreateEvent = { epochDay -> backStack.add(TodoRoute.EditEvent(epochDay = epochDay)) },
                )
            }
            entry<TodoRoute.EditTask>(transition = NavTransitions.Modal) { route ->
                TaskEditorScreen(
                    repository, reminderScheduler, route.id, route.epochDay, route.listId, route.tagId,
                    onDone = { backStack.removeLastOrNull() },
                )
            }
            entry<TodoRoute.EditEvent>(transition = NavTransitions.Modal) { route ->
                EventEditorScreen(repository, route.id, route.epochDay, onDone = { backStack.removeLastOrNull() })
            }
            entry<TodoRoute.About>(transition = NavTransitions.Modal) {
                AboutScreen(
                    appName = "Miuix Todo",
                    versionName = BuildConfig.VERSION_NAME,
                    versionCode = BuildConfig.VERSION_CODE,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
            entry<TodoRoute.Stats> { StatsScreen(repository, onBack = { backStack.removeLastOrNull() }) }
            entry<TodoRoute.Habits> { HabitsScreen(habitRepository, onBack = { backStack.removeLastOrNull() }) }
        }
    }
}

@Composable
private fun MainShell(
    repository: TaskRepository,
    homeTasks: Flow<List<Task>>,
    reminderScheduler: ReminderScheduler,
    settingsRepository: AppSettingsRepository,
    notificationsGranted: Boolean,
    exactAlarmsGranted: Boolean,
    onRequestNotifications: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onCreateTask: (TodoRoute.EditTask) -> Unit,
    onEditTask: (String) -> Unit,
    onOpenStats: () -> Unit,
    onOpenHabits: () -> Unit,
    onEditEvent: (String) -> Unit,
    onCreateEvent: (Long) -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(MainDestination.HOME) }
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    val widthDp = with(density) { windowInfo.containerSize.width.toDp() }
    val heightDp = with(density) { windowInfo.containerSize.height.toDp() }
    val showRail = widthDp >= 840.dp || (widthDp >= 600.dp && heightDp / widthDp < 1.2f)
    val railState = rememberNavigationRailState()
    val items = remember {
        listOf(
            NavigationItem("首页", Icons.Rounded.Home),
            NavigationItem("待办", Icons.Rounded.Checklist),
            NavigationItem("日历", Icons.Rounded.CalendarMonth),
            NavigationItem("其他", Icons.Rounded.MoreHoriz),
            NavigationItem("设置", Icons.Rounded.SettingsIcon),
        )
    }
    Scaffold(
        // The page-level TopAppBar owns the top system inset. The shell only
        // reserves the bottom navigation area to avoid applying the top inset twice.
        contentWindowInsets = WindowInsets.systemBars.only(WindowInsetsSides.Bottom),
        bottomBar = {
            if (!showRail) NavigationBar {
                items.forEachIndexed { index, item ->
                    val destination = MainDestination.entries[index]
                    NavigationBarItem(
                        modifier = Modifier.weight(1f),
                        icon = item.icon,
                        label = item.label,
                        selected = selected == destination,
                        onClick = { selected = destination },
                    )
                }
            }
        },
    ) { padding ->
        Row(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (showRail) {
                NavigationRail(state = railState) {
                    items.forEachIndexed { index, item ->
                        val destination = MainDestination.entries[index]
                        NavigationRailItem(
                            selected = selected == destination,
                            onClick = { selected = destination },
                            icon = item.icon,
                            label = item.label,
                        )
                    }
                }
            }
            AnimatedContent(
                targetState = selected,
                modifier = Modifier.fillMaxSize(),
                label = "main-destination",
            ) { destination ->
                when (destination) {
                    MainDestination.HOME -> HomeScreen(
                        repository = repository,
                        tasks = homeTasks,
                        onOpenTasks = { selected = MainDestination.TASKS },
                        onCreateTask = { onCreateTask(TodoRoute.EditTask()) },
                        onEditTask = onEditTask,
                        reminderScheduler = reminderScheduler,
                    )
                    MainDestination.TASKS -> TasksScreen(
                        repository = repository,
                        onCreateTask = onCreateTask,
                        onEditTask = onEditTask,
                        onOpenSettings = { selected = MainDestination.SETTINGS },
                        reminderScheduler = reminderScheduler,
                    )
                    MainDestination.CALENDAR -> CalendarScreen(
                        repository,
                        onEditTask = onEditTask,
                        onEditEvent = onEditEvent,
                        onCreateEvent = onCreateEvent,
                    )
                    MainDestination.OTHER -> OtherScreen(onOpenStats = onOpenStats, onOpenHabits = onOpenHabits)
                    MainDestination.SETTINGS -> SettingsScreen(
                        repository = settingsRepository,
                        notificationsGranted = notificationsGranted,
                        exactAlarmsGranted = exactAlarmsGranted,
                        onRequestNotifications = onRequestNotifications,
                        onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                        onOpenAbout = onOpenAbout,
                    )
                }
            }
        }
    }
}
