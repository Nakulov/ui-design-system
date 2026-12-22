package io.github.nakulov.uidesign.runtime.json

import kotlinx.serialization.serializer

const val SHAPE_NAME = "test/Shape"
const val BOX_SIDE = 2
const val CORNER = "угол"
const val DOT_JSON = "\"dot\""
const val BOX_JSON = """{"box":{"side":2}}"""
const val LABEL_JSON = """{"label":"угол"}"""
const val DOT_AS_OBJECT_JSON = """{"dot":{}}"""
const val BOX_AS_STRING_JSON = "\"box\""
const val CIRCLE_JSON = "\"circle\""
const val NUMBER_JSON = "1"
const val TWO_KEYS_JSON = """{"box":{"side":2},"dot":{}}"""
const val DOT_AS_OBJECT_MESSAGE = "test/Shape: вариант «dot» без данных записывается строкой"
const val BOX_AS_STRING_MESSAGE = "test/Shape: вариант «box» с данными записывается объектом"
const val CIRCLE_MESSAGE = "test/Shape: незнакомый вариант «circle»"
const val NUMBER_MESSAGE = "test/Shape: ожидается строка или объект с одним ключом, а не 1"
const val TWO_KEYS_MESSAGE =
    """test/Shape: ожидается строка или объект с одним ключом, а не {"box":{"side":2},"dot":{}}"""

fun makeShapeSerializer(): OneOfSerializer<Shape> {
    return OneOfSerializer(
        serialName = SHAPE_NAME,
        variants = listOf(
            OneOfVariant.Empty(name = "dot", value = Shape.Dot),
            OneOfVariant.Data(
                name = "box",
                type = Shape.Box::class,
                serializer = serializer<Shape.Box>(),
            ),
            OneOfVariant.Value(
                name = "label",
                type = Shape.Label::class,
                serializer = serializer<String>(),
                variantFunction = { value -> Shape.Label(value = value) },
                valueFunction = { variant -> variant.value },
            ),
        ),
    )
}

fun makeDot(): Shape {
    return Shape.Dot
}

fun makeBox(): Shape {
    return Shape.Box(side = BOX_SIDE)
}

fun makeLabel(): Shape {
    return Shape.Label(value = CORNER)
}
