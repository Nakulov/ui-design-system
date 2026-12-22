package io.github.nakulov.uidesign.generator.reading

private const val ID_SEPARATOR = '/'

// Прочитанный контракт: идентификатор `<слой>/<сущность>/<Имя>` — как у ссылок формата.
internal data class ContractSource(
    val id: String,
    val root: Node,
    val isPublic: Boolean,
) {

    val entity: String
        get() = id.substringBeforeLast(ID_SEPARATOR)

    val name: String
        get() = id.substringAfterLast(ID_SEPARATOR)
}
