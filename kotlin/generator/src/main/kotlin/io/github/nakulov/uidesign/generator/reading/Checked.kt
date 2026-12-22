package io.github.nakulov.uidesign.generator.reading

internal data class Checked<out T>(
    val value: T,
    val problems: List<Problem>,
)
