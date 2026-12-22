package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.uidesign.generator.reading.Constructs
import io.github.nakulov.uidesign.generator.reading.ContractSource
import io.github.nakulov.uidesign.generator.reading.Node
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

const val CHOICE_ENTITY = "core/choice"
const val CHOICE_COLOR = "#C9A227"

internal fun makeSource(
    id: String,
    isPublic: Boolean = false,
    contentConsumer: JsonObjectBuilder.() -> Unit,
): ContractSource {
    return ContractSource(
        id = id,
        root = Node(
            json = buildJsonObject(contentConsumer),
            file = "contracts/$id.json",
            place = "",
        ),
        isPublic = isPublic,
    )
}

internal fun makeProp(name: String, contentConsumer: JsonObjectBuilder.() -> Unit): JsonObject {
    return buildJsonObject {
        put(key = Constructs.NAME, value = name)
        put(key = Constructs.REQUIRED, value = true)
        contentConsumer()
    }
}

internal fun makeElement(ref: String, name: String): JsonObject {
    return buildJsonObject {
        put(key = Constructs.REF, value = ref)
        put(key = Constructs.NAME, value = name)
    }
}

internal fun makeInlineElement(ref: String): JsonObject {
    return buildJsonObject {
        put(key = Constructs.REF, value = ref)
        put(key = Constructs.INLINE, value = true)
    }
}

internal fun makeChoiceSources(): List<ContractSource> {
    return listOf(
        makeChoiceSource(),
        makeSource(id = "$CHOICE_ENTITY/Kind") {
            put(key = Constructs.TYPE, value = Constructs.ENUM)
            putJsonArray(key = Constructs.VALUES) {
                add(buildJsonObject { put(key = Constructs.NAME, value = "a") })
            }
        },
        makeSource(id = "$CHOICE_ENTITY/Percent") {
            put(key = Constructs.TYPE, value = Constructs.INTEGER)
        },
        makeSource(id = "$CHOICE_ENTITY/Empty") {
            put(key = Constructs.TYPE, value = Constructs.OBJECT)
        },
        makeSource(id = "$CHOICE_ENTITY/Box") {
            put(key = Constructs.TYPE, value = Constructs.OBJECT)
            putJsonArray(key = Constructs.PROPERTIES) {
                add(makeProp(name = "width") { put(key = Constructs.TYPE, value = Constructs.INTEGER) })
                add(makeProp(name = "kind") { put(key = Constructs.REF, value = "Kind") })
            }
        },
        makeSource(id = "$CHOICE_ENTITY/Tint") {
            put(key = Constructs.TYPE, value = Constructs.ROLE)
            put(key = Constructs.VALUE_TYPE, value = Constructs.COLOR)
            put(key = Constructs.CUSTOM, value = true)
        },
    )
}

private fun makeChoiceSource(): ContractSource {
    return makeSource(id = "$CHOICE_ENTITY/Choice", isPublic = true) {
        put(key = Constructs.TYPE, value = Constructs.ONE_OF)
        putJsonArray(key = Constructs.ONE_OF) {
            add(makeInlineElement(ref = "Kind"))
            add(
                buildJsonObject {
                    put(key = Constructs.NAME, value = "count")
                    put(key = Constructs.TYPE, value = Constructs.INTEGER)
                },
            )
            add(makeElement(ref = "Percent", name = "ratio"))
            add(makeElement(ref = "Empty", name = "none"))
            add(makeElement(ref = "Box", name = "box"))
        }
    }
}

internal fun makeChoiceName(simple: String): Name {
    return Name(entity = CHOICE_ENTITY, simple = simple)
}

internal fun makeChoiceType(simple: String, variant: String? = null): TypeUse.Declared {
    return TypeUse.Declared(name = makeChoiceName(simple), variant = variant)
}

internal fun makeChoiceAt(): Node {
    return Node(
        json = JsonObject(content = emptyMap()),
        file = "contracts/core/choice/Choice.json",
        place = "default",
    )
}

internal fun makeVariantJson(variant: String, inner: JsonElement): JsonObject {
    return buildJsonObject { put(key = variant, element = inner) }
}

internal fun makeBoxJson(): JsonObject {
    return buildJsonObject {
        putJsonObject(key = "box") { put(key = "kind", value = "a") }
    }
}

internal fun makeIntegerLiteral(number: Int): Value.Literal {
    return Value.Literal(kind = Constructs.INTEGER, json = JsonPrimitive(value = number))
}

internal fun makeColorLiteral(): Value.Literal {
    return Value.Literal(kind = Constructs.COLOR, json = JsonPrimitive(value = CHOICE_COLOR))
}

internal fun makeCountValue(): Value {
    return Value.Construct(
        type = makeChoiceType(simple = "Choice", variant = "count"),
        arguments = listOf(Constructs.VALUE to makeIntegerLiteral(number = 3)),
    )
}

internal fun makeRatioValue(): Value {
    val percent = Value.Construct(
        type = makeChoiceType(simple = "Percent"),
        arguments = listOf(Constructs.VALUE to makeIntegerLiteral(number = 5)),
    )
    return Value.Construct(
        type = makeChoiceType(simple = "Choice", variant = "ratio"),
        arguments = listOf(Constructs.VALUE to percent),
    )
}

internal fun makeBoxValue(): Value {
    return Value.Construct(
        type = makeChoiceType(simple = "Choice", variant = "box"),
        arguments = listOf("kind" to Value.Single(type = makeChoiceType(simple = "Kind", variant = "a"))),
    )
}

internal fun makeTintValue(): Value {
    return Value.Construct(
        type = makeChoiceType(simple = "Tint", variant = Constructs.CUSTOM),
        arguments = listOf(Constructs.VALUE to makeColorLiteral()),
    )
}
