package io.github.nakulov.uidesign.generator.linking

internal sealed interface Variant {

    val name: String

    // `value` — величина шкалы.
    data class Empty(
        override val name: String,
        val value: Value? = null,
    ) : Variant

    // `isValue` — вариант с одним значением без своего объекта (`{ "fixed": "m" }`): в JSON — значение поля `value`.
    data class Data(
        override val name: String,
        val fields: List<Field>,
        val isValue: Boolean = false,
    ) : Variant
}
