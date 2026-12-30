package io.github.nakulov.uidesign.generator.reading

private const val ID_SEPARATOR = '/'

// Прочитанный контракт: идентификатор `<слой>/<сущность>/<Имя>` — как у ссылок формата; `behavior` — раздел «Поведение»
// README сущности, только у главного контракта.
internal data class ContractSource(
    val id: String,
    val root: Node,
    val isPublic: Boolean,
    val behavior: String? = null,
) {

    // Сущность `<слой>/<сущность>`: в ней ищутся короткие ссылки.
    val entity: String
        get() = id.substringBeforeLast(ID_SEPARATOR)

    // Каталог файла от contracts/: из него пакет Kotlin и serial name.
    val directory: String
        get() = id.substringBeforeLast(ID_SEPARATOR)

    val name: String
        get() = id.substringAfterLast(ID_SEPARATOR)
}
