package io.github.nakulov.uidesign.runtime.json

import kotlinx.serialization.json.Json

const val REGISTERED_SIDE = 3
const val REGISTERED_BOX_JSON = """{"Box":{"side":3}}"""
const val CIRCLE_BASE_JSON = """{"Circle":{"side":3}}"""
const val BOX_NAME_JSON = "\"Box\""
const val CIRCLE_NOT_REGISTERED_MESSAGE = "test/Shape: «Circle» не зарегистрирован"
const val BOX_NAME_MESSAGE = "test/Shape: «Box» записывается объектом"
const val DOT_NOT_REGISTERED_MESSAGE = "test/Shape: Dot не зарегистрирован"

fun makeShapeBaseSerializer(): BaseSerializer<Shape> {
    return BaseSerializer(serialName = SHAPE_NAME, baseClass = Shape::class)
}

fun makeShapeJson(): Json {
    return makeBoxBuilder().build()
}

fun makeRegisteredBox(): Shape {
    return Shape.Box(side = REGISTERED_SIDE)
}

fun makeUnregisteredDot(): Shape {
    return Shape.Dot
}
