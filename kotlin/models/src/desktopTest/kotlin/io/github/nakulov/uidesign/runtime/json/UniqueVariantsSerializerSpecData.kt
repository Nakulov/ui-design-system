package io.github.nakulov.uidesign.runtime.json

const val UNIQUE_SHAPES_JSON = """["dot",{"box":{"side":2}}]"""
const val SAME_DOTS_JSON = """["dot","dot"]"""
const val SAME_BOXES_JSON = """[{"box":{"side":2}},{"box":{"side":3}}]"""
const val SAME_DOTS_MESSAGE = "test/Shape: варианты повторяются — Dot"
const val SAME_BOXES_MESSAGE = "test/Shape: варианты повторяются — Box"

fun makeUniqueShapesSerializer(): UniqueVariantsSerializer<Shape> {
    return UniqueVariantsSerializer(makeShapeSerializer())
}

fun makeUniqueShapes(): Set<Shape> {
    return setOf(makeDot(), makeBox())
}
