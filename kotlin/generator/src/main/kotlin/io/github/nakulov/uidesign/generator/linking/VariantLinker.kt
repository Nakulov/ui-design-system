package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node

// Варианты `oneOf` и значения перечислений (format.md, «Композиция типов»).
internal class VariantLinker(
    private val index: ContractIndex,
    private val resolver: TypeResolver,
    private val fields: FieldLinker,
    private val values: ValueLinker,
    private val documentation: DocumentationLinker,
) {

    fun makeEntries(source: ContractSource): List<Variant.Empty> {
        val valueType = resolver.findValueType(source)
        return source.root
            .getUnskippedChildren(Constructs.VALUES)
            .map { value ->
                Variant.Empty(
                    name = value.getText(Constructs.NAME),
                    value = valueType?.let { type -> makeScaleValue(value, type) },
                    documentation = documentation.getDocumentation(value),
                )
            }
    }

    // `shared` — тип общей величины шкалы: поля вариантов его уточняют (правило 7).
    fun makeVariants(
        union: ContractSource,
        element: Node,
        shared: TypeUse?,
    ): List<Variant> {
        if (element.isFlag(Constructs.INLINE)) {
            return makeEntries(index.getSource(union, element.getText(Constructs.REF))).map { entry ->
                entry.copy(documentation = documentation.getInlineDocumentation(entry.documentation, element))
            }
        }
        val kind = element.findString(Constructs.TYPE)
        val elementFields = if (kind == null) {
            makeReferenceFields(union, element)
        } else {
            listOf(
                Field(
                    name = Constructs.VALUE,
                    type = TypeUse.Primitive(kind = kind),
                    isRequired = true,
                    bounds = fields.makeBounds(element),
                ),
            )
        }
        val variantFields = if (shared == null) {
            elementFields
        } else {
            elementFields.map { field -> field.copy(isOverride = true) }
        }
        return listOf(
            Variant.Data(
                name = index.getVariantName(union, element),
                fields = variantFields,
                isValue = kind != null || !isVariantObject(union, element),
                documentation = documentation.getVariantDocumentation(union, element),
            ),
        )
    }

    private fun makeScaleValue(value: Node, type: TypeUse): Value {
        val json = value.findElement(Constructs.VALUE)
            ?: error(message = value.makeProblem(message = "у значения нет value").toLine())
        return values.makeValue(
            json,
            type,
            at = value,
        )
    }

    private fun isVariantObject(union: ContractSource, element: Node): Boolean =
        index.isVariantObject(index.getSource(union, element.getText(Constructs.REF)))

    // Объект из `definitions/` отдаёт варианту свои поля, другой тип — одно поле `value` (правило 4).
    private fun makeReferenceFields(union: ContractSource, element: Node): List<Field> {
        val ref = element.getText(Constructs.REF)
        val target = index.getSource(union, ref)
        return if (index.isVariantObject(target)) {
            fields.getFields(target)
        } else {
            listOf(
                Field(
                    name = Constructs.VALUE,
                    type = resolver.getDeclared(union, ref),
                    isRequired = true,
                ),
            )
        }
    }
}
