package com.example.miuix.todo.feature.calendar

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Immutable
internal data class CalendarColors(
    val gridBackground: Color,
    val gridContent: Color,
    val secondaryContent: Color,
    val accent: Color,
    val selection: Color,
    val onSelection: Color,
    val dayMarker: Color,
    val divider: Color,
    val handle: Color,
)

@Composable
internal fun calendarColors(): CalendarColors {
    val theme = MiuixTheme.colorScheme
    val dark = when (MiuixTheme.colorSchemeMode) {
        ColorSchemeMode.Dark, ColorSchemeMode.MonetDark -> true
        ColorSchemeMode.Light, ColorSchemeMode.MonetLight -> false
        else -> isSystemInDarkTheme()
    }
    val useReferenceBlue = dark && !MiuixTheme.isDynamicColor
    return CalendarColors(
        gridBackground = if (dark) theme.surface else theme.surfaceContainer,
        gridContent = if (dark) theme.onSurface else theme.onSurfaceContainer,
        secondaryContent = theme.onSurfaceVariantSummary,
        accent = if (useReferenceBlue) Color(0xFF4384F0) else theme.primary,
        // Use a deeper fill so small white lunar labels stay legible on selected days.
        selection = if (useReferenceBlue) Color(0xFF2D6FD8) else theme.primary,
        onSelection = theme.onPrimary,
        dayMarker = if (useReferenceBlue) theme.onSurfaceVariantActions else theme.primary,
        divider = theme.dividerLine,
        handle = if (useReferenceBlue) Color(0xFF595959) else theme.dividerLine,
    )
}
