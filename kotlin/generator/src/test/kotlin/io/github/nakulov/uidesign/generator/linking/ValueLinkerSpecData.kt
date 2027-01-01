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
const val CHOICE_TYPE = "Choice"
const val KIND_TYPE = "Kind"
const val KIND_PROP = "kind"
const val KIND_ENTRY = "a"
const val PERCENT_TYPE = "Percent"
const val EMPTY_TYPE = "Empty"
const val BOX_TYPE = "Box"
const val BOX_VARIANT = "box"
const val TINT_TYPE = "Tint"
const val KIND_REF = "$CHOICE_ENTITY/$KIND_TYPE"
const val PERCENT_REF = "$CHOICE_ENTITY/$PERCENT_TYPE"
const val EMPTY_REF = "$CHOICE_ENTITY/$EMPTY_TYPE"
const val BOX_REF = "$CHOICE_ENTITY/$BOX_TYPE"
const val COUNT_VARIANT = "count"
const val RATIO_VARIANT = "ratio"
const val NONE_VARIANT = "none"
const val WIDTH = "width"
const val MISSING_VARIANT = "missing"
const val ROLE_NAME = "brand"
const val CHOICE_PLACE = "contracts/core/choice/Choice.json, default"
const val NO_VARIANT_MESSAGE = "$CHOICE_PLACE: нет варианта «$MISSING_VARIANT»"
const val NOT_VARIANT_MESSAGE = "$CHOICE_PLACE: «{}» — не вариант"
const val NOT_OBJECT_MESSAGE = "$CHOICE_PLACE: «3» — не объект"
const val NOT_ENTRY_MESSAGE = "$CHOICE_PLACE: «1» — не имя значения"
const val PAYLOAD_MESSAGE = "$CHOICE_PLACE: «1» — не значение payload"
const val ITEMS_MESSAGE = "$CHOICE_PLACE: у массива и параметра типа значения нет"
const val ROLE_MESSAGE = "$CHOICE_PLACE: роль «\"$ROLE_NAME\"» в значении: роли задаёт продукт"

internal fun makeIntegerItems(): TypeUse {
    return TypeUse.Items(item = TypeUse.Primitive(kind = Constructs.INTEGER), isUnique = false)
}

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
        makeSource(id = KIND_REF) {
            put(key = Constructs.TYPE, value = Constructs.ENUM)
            putJsonArray(key = Constructs.VALUES) {
                add(buildJsonObject { put(key = Constructs.NAME, value = KIND_ENTRY) })
            }
        },
        makeSource(id = PERCENT_REF) {
            put(key = Constructs.TYPE, value = Constructs.INTEGER)
        },
        makeSource(id = EMPTY_REF) {
            put(key = Constructs.TYPE, value = Constructs.OBJECT)
        },
        makeSource(id = BOX_REF) {
            put(key = Constructs.TYPE, value = Constructs.OBJECT)
            putJsonArray(key = Constructs.PROPERTIES) {
                add(makeProp(name = WIDTH) { put(key = Constructs.TYPE, value = Constructs.INTEGER) })
                add(makeProp(name = KIND_PROP) { put(key = Constructs.REF, value = KIND_REF) })
            }
        },
        makeSource(id = "$CHOICE_ENTITY/$TINT_TYPE") {
            put(key = Constructs.TYPE, value = Constructs.ROLE)
            put(key = Constructs.VALUE_TYPE, value = Constructs.COLOR)
            put(key = Constructs.CUSTOM, value = true)
        },
    )
}

private fun makeChoiceSource(): ContractSource {
    return makeSource(id = "$CHOICE_ENTITY/$CHOICE_TYPE", isPublic = true) {
        put(key = Constructs.TYPE, value = Constructs.ONE_OF)
        putJsonArray(key = Constructs.ONE_OF) {
            add(makeInlineElement(ref = KIND_REF))
            add(
                buildJsonObject {
                    put(key = Constructs.NAME, value = COUNT_VARIANT)
                    put(key = Constructs.TYPE, value = Constructs.INTEGER)
                },
            )
            add(makeElement(ref = PERCENT_REF, name = RATIO_VARIANT))
            add(makeElement(ref = EMPTY_REF, name = NONE_VARIANT))
            add(makeElement(ref = BOX_REF, name = BOX_VARIANT))
        }
    }
}

internal fun makeChoiceName(simple: String): Name {
    return Name(directory = CHOICE_ENTITY, simple = simple)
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
        putJsonObject(key = BOX_VARIANT) { put(key = KIND_PROP, value = KIND_ENTRY) }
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
        type = makeChoiceType(simple = CHOICE_TYPE, variant = COUNT_VARIANT),
        arguments = listOf(Constructs.VALUE to makeIntegerLiteral(number = 3)),
    )
}

internal fun makeRatioValue(): Value {
    val percent = Value.Construct(
        type = makeChoiceType(simple = PERCENT_TYPE),
        arguments = listOf(Constructs.VALUE to makeIntegerLiteral(number = 5)),
    )
    return Value.Construct(
        type = makeChoiceType(simple = CHOICE_TYPE, variant = RATIO_VARIANT),
        arguments = listOf(Constructs.VALUE to percent),
    )
}

internal fun makeBoxValue(): Value {
    return Value.Construct(
        type = makeChoiceType(simple = CHOICE_TYPE, variant = BOX_VARIANT),
        arguments = listOf(KIND_PROP to Value.Single(type = makeChoiceType(simple = KIND_TYPE, variant = KIND_ENTRY))),
    )
}

internal fun makeTintValue(): Value {
    return Value.Construct(
        type = makeChoiceType(simple = "TintCustom"),
        arguments = listOf(Constructs.VALUE to makeColorLiteral()),
    )
}
