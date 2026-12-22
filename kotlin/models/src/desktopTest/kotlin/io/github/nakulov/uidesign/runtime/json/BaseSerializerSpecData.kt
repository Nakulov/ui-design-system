package io.github.nakulov.uidesign.runtime.json

import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

const val BASE_NAME = "test/Shape"
const val REGISTERED_SIDE = 3
const val REGISTERED_BOX_JSON = """{"Box":{"side":3}}"""
const val CIRCLE_BASE_JSON = """{"Circle":{"side":3}}"""
const val BOX_NAME_JSON = "\"Box\""
const val CIRCLE_NOT_REGISTERED_MESSAGE = "test/Shape: «Circle» не зарегистрирован"
const val BOX_NAME_MESSAGE = "test/Shape: «Box» записывается объектом"
const val DOT_NOT_REGISTERED_MESSAGE = "test/Shape: Dot не зарегистрирован"

fun makeShapeBaseSerializer(): BaseSerializer<Shape> {
    return BaseSerializer(serialName = BASE_NAME, baseClass = Shape::class)
}

fun makeShapeJson(): Json {
    val builder = UiDesignJsonBuilder()
    builder.implementation(
        base = Shape::class,
        type = Shape.Box::class,
        serializer = serializer<Shape.Box>(),
    )
    return builder.build()
}

fun makeRegisteredBox(): Shape {
    return Shape.Box(side = REGISTERED_SIDE)
}

fun makeUnregisteredDot(): Shape {
    return Shape.Dot
}
