package io.github.nakulov.uidesign.generator.linking

internal data class Field(
    val name: String,
    val type: TypeUse,
    val isRequired: Boolean,
    val bounds: Bounds = Bounds(),
    val isOverride: Boolean = false,
    val default: Value? = null,
    val defaultsTo: String? = null,
    val notLessThan: String? = null,
    // Поле базовой модели сужено до одного варианта oneOf: в JSON остаётся обёртка варианта.
    val isNarrowed: Boolean = false,
)
