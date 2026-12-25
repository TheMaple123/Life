package com.example.miuix.todo.core.navigation

import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavKey

@Serializable
sealed interface TodoRoute : NavKey {
    @Serializable
    data object Main : TodoRoute

    @Serializable
    data class EditTask(
        val id: String? = null,
        val epochDay: Long? = null,
        val listId: String? = null,
        val tagId: String? = null,
    ) : TodoRoute

    @Serializable
    data class EditEvent(val id: String? = null, val epochDay: Long? = null) : TodoRoute

    @Serializable
    data class HabitDetail(val id: String) : TodoRoute

    @Serializable
    data object Stats : TodoRoute

    @Serializable
    data object Settings : TodoRoute

    @Serializable
    data object About : TodoRoute

}
