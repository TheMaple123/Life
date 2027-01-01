package com.example.miuix.todo.core.navigation

import com.example.miuix.todo.core.model.TaskMode
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import top.yukonga.miuix.kmp.nav.core.NavKey

object TaskModeRouteSerializer : KSerializer<TaskMode> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("TaskMode", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: TaskMode) = encoder.encodeString(value.name)
    override fun deserialize(decoder: Decoder): TaskMode =
        decoder.decodeString().let { name -> TaskMode.entries.firstOrNull { it.name == name } ?: TaskMode.NORMAL }
}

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
        @Serializable(with = TaskModeRouteSerializer::class)
        val initialMode: TaskMode = TaskMode.NORMAL,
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
