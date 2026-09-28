package com.example.miuix.todo.core.domain

import com.example.miuix.todo.core.model.AppSettings
import com.example.miuix.todo.core.model.AppThemeMode
import kotlinx.coroutines.flow.Flow

interface AppSettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: AppThemeMode)
    suspend fun setDynamicColor(enabled: Boolean)
}
