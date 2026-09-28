package com.example.miuix.todo.core.data

import android.content.Context
import com.example.miuix.todo.core.domain.AppSettingsRepository
import com.example.miuix.todo.core.model.AppSettings
import com.example.miuix.todo.core.model.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SharedPreferencesSettingsRepository(context: Context) : AppSettingsRepository {
    private val preferences = context.applicationContext.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
    private val mutableSettings = MutableStateFlow(readSettings())

    override val settings = mutableSettings.asStateFlow()

    override suspend fun setThemeMode(mode: AppThemeMode) {
        preferences.edit().putString(KEY_THEME_MODE, mode.name).apply()
        mutableSettings.value = mutableSettings.value.copy(themeMode = mode)
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
        mutableSettings.value = mutableSettings.value.copy(dynamicColor = enabled)
    }

    private fun readSettings() = AppSettings(
        themeMode = preferences.getString(KEY_THEME_MODE, null)
            ?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
            ?: AppThemeMode.SYSTEM,
        dynamicColor = preferences.getBoolean(KEY_DYNAMIC_COLOR, false),
    )

    private companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_DYNAMIC_COLOR = "dynamic_color"
    }
}
