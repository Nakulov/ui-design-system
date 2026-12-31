package io.github.nakulov.uidesign.generator.linking

// Каталог файла контракта от contracts/ хранится отдельно от имени: из него — пакет Kotlin и serial name.
internal data class Name(
    val directory: String,
    val simple: String,
)
