package io.github.nakulov.uidesign.generator.emitting

// Граница числового поля: `code` — литерал Kotlin по типу поля (`100`, `0.5f`).
internal data class BoundLimit(
    val kind: BoundKind,
    val value: Double,
    val code: String,
)
