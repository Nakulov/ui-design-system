package io.github.nakulov.uidesign.generator.reading

private const val ID_SEPARATOR = "/"
private const val ENTITY_SEGMENTS = 2

// Прочитанный контракт: идентификатор — путь файла от contracts/ без `.json`, как у ссылок формата
// (`components/text/definitions/TextColor`); `behavior` — раздел «Поведение» README сущности,
// только у главного контракта.
internal data class ContractSource(
    val id: String,
    val root: Node,
    val isPublic: Boolean,
    val behavior: String? = null,
) {

    // Сущность `<слой>/<сущность>`: в ней ищутся короткие ссылки.
    val entity: String
        get() = id.split(ID_SEPARATOR)
            .take(n = ENTITY_SEGMENTS)
            .joinToString(separator = ID_SEPARATOR)

    // Каталог файла от contracts/: из него пакет Kotlin и serial name.
    val directory: String
        get() = id.substringBeforeLast(ID_SEPARATOR)

    val name: String
        get() = id.substringAfterLast(ID_SEPARATOR)
}
