package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node

// Ссылки — по docs/project/contracts/format.md, «Ссылки на другие контракты».
internal class ContractIndex(
    sources: List<ContractSource>,
) {

    private val byId = sources.associateBy { source -> source.id }

    // Имена контрактов уникальны во всём contracts/ (files.md, «Структура каталогов»):
    // пара «сущность + имя» однозначна.
    private val byEntityName = sources.associateBy { source -> "${source.entity}/${source.name}" }

    fun findSource(from: ContractSource, ref: String): ContractSource? = if ('/' in ref) {
        // Данные ещё ссылаются на определения без каталога внутри сущности (`components/text/TextColor`): их переводит
        // PR 4 задачи #488, до него старая форма ищется по сущности и имени.
        byId[ref] ?: byEntityName[ref]
    } else {
        byEntityName["${from.entity}/$ref"]
    }

    fun getSource(from: ContractSource, ref: String): ContractSource =
        findSource(from, ref) ?: error(message = "${from.root.file}: контракт «$ref» не найден")

    fun getSourceByName(name: Name): ContractSource = byId.getValue(key = "${name.directory}/${name.simple}")

    fun getName(source: ContractSource): Name = Name(directory = source.directory, simple = source.name)

    // Имя варианта: `name` элемента или имя контракта с маленькой буквы («Композиция типов», правило 2).
    fun getVariantName(union: ContractSource, element: Node): String = element.findString(Constructs.NAME)
        ?: getSource(union, element.getText(Constructs.REF)).name
            .replaceFirstChar { char -> char.lowercaseChar() }

    // Объект из `definitions/`: в варианте `oneOf` его поля становятся данными варианта («Типы в коде»).
    fun isVariantObject(source: ContractSource): Boolean = source.root
        .findString(Constructs.TYPE) == Constructs.OBJECT && !source.isPublic

    // Элементы массива — открытый `oneOf` (format.md, «Композиция типов», правило 8): `events` с `Event`.
    fun findOpenItem(type: TypeUse): Name? = ((type as? TypeUse.Items)?.item as? TypeUse.Declared)
        ?.name
        ?.takeIf { name -> getSourceByName(name).root.isFlag(Constructs.OPEN) }

    // Набор открытого `oneOf` у реализации — тип в её каталоге: `Event` у `Text` — `components/text/TextEvent`.
    fun getSubsetName(owner: ContractSource, open: Name): Name =
        Name(directory = owner.directory, simple = "${owner.name}${open.simple}")
}
