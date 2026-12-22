package io.github.nakulov.uidesign.generator.linking

// Сущность `<слой>/<сущность>` хранится отдельно от имени: из неё — пакет Kotlin.
internal data class Name(
    val entity: String,
    val simple: String,
)
