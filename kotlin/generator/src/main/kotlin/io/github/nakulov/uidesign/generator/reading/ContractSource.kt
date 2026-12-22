package io.github.nakulov.uidesign.generator.reading

// Прочитанный контракт: идентификатор `<слой>/<сущность>/<Имя>` — как у ссылок формата.
internal data class ContractSource(
    val id: String,
    val root: Node,
    val isPublic: Boolean,
) {

    val entity: String
        get() = id.substringBeforeLast(delimiter = '/')

    val name: String
        get() = id.substringAfterLast(delimiter = '/')
}
