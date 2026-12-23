package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonPrimitive

private const val INTERACTION_SUFFIX = "Interaction"
private const val EVENT_FIELD = "event"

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

            Constructs.ONE_OF -> if (root.isFlag(Constructs.OPEN)) {
                makeOpen(source)
            } else {
                makeUnion(source)
            }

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

    // Типы уточнений реализации: набор открытого `oneOf` на поле его элементов (format.md, «Композиция типов»,
    // правило 8) — `TextEvent` рядом с `Text`.
    fun findNarrowedTypes(source: ContractSource): List<Declaration> {
        val ref = source.root.findString(Constructs.EXTENDS)
        if (ref == null || !graph.isEmitted(source)) {
            return emptyList()
        }
        val baseFields = fields.getOwnFields(index.getSource(source, ref))
            .associateBy { field -> field.name }
        return source.root
            .getChildren(Constructs.OVERRIDES)
            .flatMap { override ->
                val open = baseFields[override.getText(Constructs.NAME)]
                    ?.let { field -> index.findOpenItem(field.type) }
                if (open == null) {
                    emptyList()
                } else {
                    makeSubsetTypes(
                        owner = source,
                        open = open,
                        override = override,
                    )
                }
            }
    }

    // У набора с вариантами — взаимодействие; у пустого (`BadgeEvent`) — нет.
    private fun makeSubsetTypes(
        owner: ContractSource,
        open: Name,
        override: Node,
    ): List<Declaration> {
        val subset = makeSubset(
            owner = owner,
            open = open,
            override = override,
        )
        val interaction = subset.variants
            .takeIf { variants -> variants.isNotEmpty() }
            ?.let { variants ->
                makeInteraction(
                    owner = owner,
                    subset = subset.name,
                    override = override,
                    variants = variants.map { variant -> variant.name },
                )
            }
        return listOfNotNull(subset, interaction)
    }

    // Взаимодействие (format.md, «Типы в коде»): вариант на событие набора — поле `event`, по `results` — `value`.
    private fun makeInteraction(
        owner: ContractSource,
        subset: Name,
        override: Node,
        variants: List<String>,
    ): Declaration.InteractionType {
        val results = override.findChild(Constructs.RESULTS)
        return Declaration.InteractionType(
            name = Name(entity = owner.entity, simple = "${owner.name}$INTERACTION_SUFFIX"),
            variants = variants.map { variant ->
                val event = Field(
                    name = EVENT_FIELD,
                    type = TypeUse.Declared(name = subset, variant = variant),
                    isRequired = true,
                    isOverride = true,
                )
                val value = results?.findChild(variant)
                    ?.let { result ->
                        Field(
                            name = Constructs.VALUE,
                            type = resolver.getType(owner, result),
                            isRequired = true,
                        )
                    }
                Variant.Data(name = variant, fields = listOfNotNull(event, value))
            },
        )
    }

    // Варианты набора — из `variants` уточнения, поля — общие поля открытого `oneOf` с `override`.
    private fun makeSubset(
        owner: ContractSource,
        open: Name,
        override: Node,
    ): Declaration.UnionType {
        val shared = getOpenFields(index.getSourceByName(open)).map { field -> field.copy(isOverride = true) }
        val variants = (override.findElement(Constructs.VARIANTS) as? JsonArray).orEmpty()
            .map { variant -> Variant.Data(name = variant.jsonPrimitive.content, fields = shared) }
        return Declaration.UnionType(
            name = index.getSubsetName(owner, open),
            variants = variants,
            parent = open,
        )
    }

    private fun makeOpen(open: ContractSource): Declaration.OpenType = Declaration.OpenType(
        name = index.getName(open),
        variants = open.root
            .getUnskippedChildren(Constructs.ONE_OF)
            .map { element -> index.getVariantName(open, element) },
        fields = getOpenFields(open),
    )

    // Все элементы открытого `oneOf` ссылаются на один объект: его поля — общие поля сущности.
    private fun getOpenFields(open: ContractSource): List<Field> {
        val element = open.root
            .getUnskippedChildren(Constructs.ONE_OF)
            .first()
        return fields.getFields(index.getSource(open, element.getText(Constructs.REF)))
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
