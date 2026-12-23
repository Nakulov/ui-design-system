package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node

// null — своего класса у контракта нет.
internal class DeclarationLinker(
    private val index: ContractIndex,
    private val graph: ContractGraph,
    private val resolver: TypeResolver,
    private val fields: FieldLinker,
    private val values: ValueLinker,
) {

    fun findDeclaration(source: ContractSource): Declaration? {
        if (!graph.isEmitted(source)) {
            return null
        }
        val name = index.getName(source)
        val root = source.root
        return when (val kind = root.getText(Constructs.TYPE)) {
            Constructs.OBJECT -> findObject(source)

            Constructs.BASE -> Declaration.BaseType(name = name, fields = fields.getOwnFields(source))

            Constructs.ENUM -> makeEnum(source)

            Constructs.ONE_OF -> makeUnion(source)

            Constructs.ROLE -> Declaration.RoleType(
                name = name,
                valueType = resolver.findValueType(source) ?: error(message = "${root.file}: у роли нет valueType"),
                isCustom = root.isFlag(Constructs.CUSTOM),
            )

            else -> Declaration.NamedType(
                name = name,
                kind = kind,
                bounds = fields.makeBounds(root),
            )
        }
    }

    private fun findObject(source: ContractSource): Declaration? {
        val placement = graph.getPlacement(source)
        val hasClass = placement == Placement.Own || placement == Placement.Copied(hasOwnClass = true)
        val parent = source.root.findString(Constructs.EXTENDS)
            ?.let { ref -> index.getName(index.getSource(source, ref)) }
        return if (hasClass) {
            Declaration.ObjectType(
                name = index.getName(source),
                fields = fields.getFields(source),
                parent = parent,
                bound = graph.findBound(source),
            )
        } else {
            null
        }
    }

    private fun makeEnum(source: ContractSource): Declaration.EnumType {
        val valueType = resolver.findValueType(source)
        return Declaration.EnumType(
            name = index.getName(source),
            entries = makeEntries(source, valueType),
            valueType = valueType,
        )
    }

    private fun makeEntries(source: ContractSource, valueType: TypeUse?): List<Variant.Empty> = source.root
        .getUnskippedChildren(Constructs.VALUES)
        .map { value ->
            Variant.Empty(
                name = value.getText(Constructs.NAME),
                value = valueType?.let { type -> makeScaleValue(value, type) },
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

    private fun makeUnion(union: ContractSource): Declaration.UnionType {
        val elements = union.root
            .getUnskippedChildren(Constructs.ONE_OF)
        val shared = elements.filter { element -> element.isFlag(Constructs.INLINE) }
            .firstNotNullOfOrNull { element ->
                resolver.findValueType(index.getSource(union, element.getText(Constructs.REF)))
            }
        return Declaration.UnionType(
            name = index.getName(union),
            variants = elements.flatMap { element ->
                makeVariants(
                    union,
                    element,
                    shared,
                )
            },
            shared = shared,
        )
    }

    private fun makeVariants(
        union: ContractSource,
        element: Node,
        shared: TypeUse?,
    ): List<Variant> {
        if (element.isFlag(Constructs.INLINE)) {
            val source = index.getSource(union, element.getText(Constructs.REF))
            return makeEntries(source, resolver.findValueType(source))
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
            ),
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
