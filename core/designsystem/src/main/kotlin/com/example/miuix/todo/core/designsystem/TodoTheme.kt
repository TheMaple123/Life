package com.example.miuix.todo.core.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.miuix.todo.core.model.AppSettings
import com.example.miuix.todo.core.model.AppThemeMode
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun TodoTheme(settings: AppSettings, content: @Composable () -> Unit) {
    val mode = when (settings.themeMode) {
        AppThemeMode.SYSTEM -> if (settings.dynamicColor) ColorSchemeMode.MonetSystem else ColorSchemeMode.System
        AppThemeMode.LIGHT -> if (settings.dynamicColor) ColorSchemeMode.MonetLight else ColorSchemeMode.Light
        AppThemeMode.DARK -> if (settings.dynamicColor) ColorSchemeMode.MonetDark else ColorSchemeMode.Dark
    }
    val controller = remember(mode) { ThemeController(mode) }
    MiuixTheme(controller = controller, content = content)
}
