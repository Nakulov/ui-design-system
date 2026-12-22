package io.github.nakulov.uidesign.runtime.json

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Модель для спек runtime.json: варианты oneOf трёх видов записи и реализация базовой модели (Box).
sealed interface Shape {

    data object Dot : Shape

    @Serializable
    @SerialName("Box")
    data class Box(
        @SerialName("side")
        val side: Int,
        @SerialName("label")
        val label: String? = null,
    ) : Shape

    data class Label(
        val value: String,
    ) : Shape
}
