package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node

internal class TypeResolver(
    private val index: ContractIndex,
    private val graph: ContractGraph,
) {

    fun getType(owner: ContractSource, node: Node): TypeUse {
        val kind = node.findString(Constructs.TYPE)
        return when (kind) {
            null -> getDeclared(owner, node.getText(Constructs.REF))

            Constructs.ARRAY -> TypeUse.Items(
                item = getType(owner, node.getChild(Constructs.ITEMS)),
                isUnique = node.isFlag(Constructs.UNIQUE_VARIANTS),
            )

            else -> TypeUse.Primitive(kind = kind)
        }
    }

    // Объект-вариант — класс варианта (`Appearance.Plain`); обобщённый объект — с границей.
    fun getDeclared(owner: ContractSource, ref: String): TypeUse.Declared {
        val target = index.getSource(owner, ref)
        val placement = graph.getPlacement(target)
        return when {
            index.isVariantObject(target) && placement is Placement.AsVariant -> TypeUse.Declared(
                name = index.getName(placement.union),
                variant = placement.variant,
            )

            else -> TypeUse.Declared(name = index.getName(target), bound = graph.findBound(target))
        }
    }

    // Тип величин шкалы (format.md, «Перечисления», «Открытые шкалы»); без `valueType` — null.
    fun findValueType(source: ContractSource): TypeUse? {
        val root = source.root
        val reference = root.findChild(Constructs.VALUE_TYPE)
        val kind = root.findString(Constructs.VALUE_TYPE)
        return when {
            reference != null -> getType(source, reference)
            kind != null -> TypeUse.Primitive(kind = kind)
            else -> null
        }
    }
}
