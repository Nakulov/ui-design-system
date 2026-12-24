package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive

// Сначала поля базовой модели с уточнениями `overrides`, затем свои: порядок параметров в коде.
internal class FieldLinker(
    private val index: ContractIndex,
    private val graph: ContractGraph,
    private val resolver: TypeResolver,
    private val values: ValueLinker,
    private val documentation: DocumentationLinker,
) {

    fun getFields(source: ContractSource): List<Field> {
        val root = source.root
        val overrides = root.getChildren(Constructs.OVERRIDES)
            .associateBy { item -> item.getText(Constructs.NAME) }
        val inherited = root.findString(Constructs.EXTENDS)
            ?.let { ref -> getOwnFields(index.getSource(source, ref)) }
            .orEmpty()
            .map { field ->
                makeNarrowed(
                    source,
                    field,
                    overrides[field.name],
                )
            }
        return inherited + getOwnFields(source)
    }

    fun getOwnFields(source: ContractSource): List<Field> = source.root
        .getUnskippedChildren(Constructs.PROPERTIES)
        .map { prop -> makeField(source, prop) }

    fun makeBounds(node: Node): Bounds = Bounds(
        min = node.findNumber(Constructs.MIN),
        exclusiveMin = node.findNumber(Constructs.EXCLUSIVE_MIN),
        max = node.findNumber(Constructs.MAX),
    )

    private fun makeField(source: ContractSource, prop: Node): Field {
        val type = if (graph.isParameter(source, prop)) {
            TypeUse.Parameter
        } else {
            resolver.getType(source, prop)
        }
        return Field(
            name = prop.getText(Constructs.NAME),
            type = type,
            isRequired = prop.isFlag(Constructs.REQUIRED),
            bounds = makeBounds(prop),
            default = findDefault(prop, type),
            defaultsTo = prop.findString(Constructs.DEFAULTS_TO),
            notLessThan = prop.findString(Constructs.NOT_LESS_THAN),
            documentation = documentation.getDocumentation(prop),
        )
    }

    // Поле базовой модели в реализации: `override`; элементы открытого `oneOf` — набор реализации (`TextEvent`),
    // один вариант `oneOf` сужает тип, `default` уточнения.
    private fun makeNarrowed(
        owner: ContractSource,
        field: Field,
        override: Node?,
    ): Field {
        if (override == null) {
            return field.copy(isOverride = true)
        }
        val only = (override.findElement(Constructs.VARIANTS) as? JsonArray)?.singleOrNull()
            .let { variant -> (variant as? JsonPrimitive)?.content }
        val type = field.type
        val open = index.findOpenItem(type)
        val narrowed = when {
            open != null && type is TypeUse.Items ->
                type.copy(item = TypeUse.Declared(name = index.getSubsetName(owner, open)))

            only != null && type is TypeUse.Declared && isUnion(type) -> type.copy(variant = only)

            else -> type
        }
        return field.copy(
            type = narrowed,
            isOverride = true,
            default = findDefault(override, type) ?: field.default,
            isNarrowed = narrowed is TypeUse.Declared && narrowed != type,
        )
    }

    private fun findDefault(node: Node, type: TypeUse): Value? = node.findElement(Constructs.DEFAULT)?.let { json ->
        values.makeValue(
            json,
            type,
            at = node,
        )
    }

    private fun isUnion(type: TypeUse.Declared): Boolean = index.getSourceByName(type.name)
        .root
        .findString(Constructs.TYPE) == Constructs.ONE_OF
}
