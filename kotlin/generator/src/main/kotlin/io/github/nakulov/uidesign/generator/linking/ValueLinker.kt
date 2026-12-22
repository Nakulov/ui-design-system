package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// Значения уже проверил tools/validate.py (docs/project/contracts/format.md, «Запись значений»): нарушение формата
// здесь — исключение с файлом и местом, а не пропуск.
internal class ValueLinker(
    private val index: ContractIndex,
    private val resolver: TypeResolver,
) {

    fun makeValue(
        json: JsonElement,
        type: TypeUse,
        at: Node,
    ): Value = when (type) {
        is TypeUse.Primitive -> makeLiteral(
            json = json,
            kind = type.kind,
            at = at,
        )

        is TypeUse.Declared -> makeDeclared(
            json = json,
            type = type,
            at = at,
        )

        is TypeUse.Items, TypeUse.Parameter -> fail(at, message = "у массива и параметра типа значения нет")
    }

    private fun makeLiteral(
        json: JsonElement,
        kind: String,
        at: Node,
    ): Value {
        val primitive = json as? JsonPrimitive
        if (primitive == null || kind == Constructs.PAYLOAD) {
            fail(at, message = "«$json» — не значение $kind")
        }
        return Value.Literal(kind = kind, json = primitive)
    }

    private fun makeDeclared(
        json: JsonElement,
        type: TypeUse.Declared,
        at: Node,
    ): Value {
        val variant = type.variant ?: return makeByKind(
            json = json,
            type = type,
            at = at,
        )
        return makeVariant(
            union = index.getSourceByName(type.name),
            variant = variant,
            inner = json,
            at = at,
        )
    }

    private fun makeByKind(
        json: JsonElement,
        type: TypeUse.Declared,
        at: Node,
    ): Value {
        val source = index.getSourceByName(type.name)
        return when (
            val kind = source.root
                .getText(Constructs.TYPE)
        ) {
            Constructs.OBJECT -> makeObject(
                source = source,
                type = type,
                json = json,
                at = at,
            )

            Constructs.ENUM -> Value.Single(type = type.copy(variant = makeText(json, at)))

            Constructs.ONE_OF -> makeUnion(
                union = source,
                json = json,
                at = at,
            )

            Constructs.ROLE -> makeCustom(
                role = source,
                json = json,
                at = at,
            )

            in Constructs.named -> makeWrapped(
                type,
                makeLiteral(
                    json = json,
                    kind = kind,
                    at = at,
                ),
            )

            else -> fail(at, message = "у базовой модели значения нет")
        }
    }

    private fun makeText(json: JsonElement, at: Node): String =
        (json as? JsonPrimitive)?.takeIf { primitive -> primitive.isString }
            ?.content
            ?: fail(at, message = "«$json» — не имя значения")

    private fun makeUnion(
        union: ContractSource,
        json: JsonElement,
        at: Node,
    ): Value {
        if (json is JsonPrimitive) {
            return Value.Single(type = TypeUse.Declared(name = index.getName(union), variant = makeText(json, at)))
        }
        val entry = (json as? JsonObject)?.entries
            ?.singleOrNull()
            ?: fail(at, message = "«$json» — не вариант")
        return makeVariant(
            union = union,
            variant = entry.key,
            inner = entry.value,
            at = at,
        )
    }

    private fun makeVariant(
        union: ContractSource,
        variant: String,
        inner: JsonElement,
        at: Node,
    ): Value {
        val element = union.root
            .getChildren(Constructs.ONE_OF)
            .filterNot { item -> item.isFlag(Constructs.INLINE) }
            .firstOrNull { item -> index.getVariantName(union, item) == variant }
            ?: fail(at, message = "нет варианта «$variant»")
        val type = TypeUse.Declared(name = index.getName(union), variant = variant)
        val kind = element.findString(Constructs.TYPE)
        val ref = element.findString(Constructs.REF)
        val target = ref?.let { reference -> index.getSource(union, reference) }
        val value = when {
            kind != null -> makeLiteral(
                json = inner,
                kind = kind,
                at = at,
            )

            ref == null || target == null -> fail(at, message = "у варианта «$variant» нет типа")

            index.isVariantObject(target) -> return makeObject(
                source = target,
                type = type,
                json = inner,
                at = at,
            )

            else -> makeValue(
                json = inner,
                type = resolver.getDeclared(union, ref),
                at = at,
            )
        }
        return makeWrapped(type, value)
    }

    private fun makeObject(
        source: ContractSource,
        type: TypeUse.Declared,
        json: JsonElement,
        at: Node,
    ): Value {
        val values = json as? JsonObject ?: fail(at, message = "«$json» — не объект")
        val props = source.root
            .getUnskippedChildren(Constructs.PROPERTIES)
        val arguments = props.filter { prop -> prop.getText(Constructs.NAME) in values }
            .map { prop ->
                val name = prop.getText(Constructs.NAME)
                name to makeValue(
                    json = values.getValue(name),
                    type = resolver.getType(source, prop),
                    at = at,
                )
            }
        return if (props.isEmpty()) {
            Value.Single(type = type)
        } else {
            Value.Construct(type = type, arguments = arguments)
        }
    }

    private fun makeCustom(
        role: ContractSource,
        json: JsonElement,
        at: Node,
    ): Value {
        val custom = (json as? JsonObject)?.get(Constructs.CUSTOM)
            ?: fail(at, message = "роль «$json» в значении: роли задаёт продукт")
        val valueType = resolver.findValueType(role) ?: fail(at, message = "у роли нет valueType")
        val type = TypeUse.Declared(name = index.getName(role), variant = Constructs.CUSTOM)
        val value = makeValue(
            json = custom,
            type = valueType,
            at = at,
        )
        return makeWrapped(type, value)
    }

    private fun makeWrapped(type: TypeUse.Declared, value: Value): Value =
        Value.Construct(type = type, arguments = listOf(Constructs.VALUE to value))

    private fun fail(at: Node, message: String): Nothing = error(message = at.makeProblem(message).toLine())
}
