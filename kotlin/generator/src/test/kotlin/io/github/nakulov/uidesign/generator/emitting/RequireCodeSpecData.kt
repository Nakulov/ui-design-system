package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.uidesign.generator.linking.Bounds
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Field
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.linking.TypeUse
import io.github.nakulov.uidesign.generator.linking.Variant
import io.github.nakulov.uidesign.generator.reading.Constructs

const val MIN_CODE = "require(`value` >= 0) { \"value: меньше 0\" }\n"
const val FRACTION_CODE = "require(fraction == null || fraction > 0f) { \"fraction: должно быть больше 0\" }\n" +
    "require(fraction == null || fraction <= 1f) { \"fraction: больше 1\" }\n"
const val PRIMITIVE_ORDER_CODE = "require(high.toDouble() >= low.toDouble()) { \"high: меньше low\" }\n"
const val SHARED_ORDER_CODE =
    "require((max?.value?.toDouble() ?: Double.POSITIVE_INFINITY) >= min.value.toDouble()) { \"max: меньше min\" }\n"
const val VARIANT_ORDER_CODE = "require(((max as? io.github.nakulov.uidesign.components.text.MaxLines.Count)" +
    "?.value?.toDouble() ?: Double.POSITIVE_INFINITY) >= ((min as? " +
    "io.github.nakulov.uidesign.components.text.MaxLines.Count)?.value?.toDouble() ?: Double.NEGATIVE_INFINITY))" +
    " { \"max: меньше min\" }\n"
const val FRACTION_MIN_CODE = "require(ratio >= 0.5f) { \"ratio: меньше 0.5\" }\n"

internal fun makeFractionMinFields(): List<Field> {
    return listOf(
        Field(
            name = "ratio",
            type = TypeUse.Primitive(kind = Constructs.FLOAT),
            isRequired = true,
            bounds = Bounds(min = 0.5),
        ),
    )
}

internal fun makeNotNumberOrderFields(): List<Field> {
    val sizing = TypeUse.Declared(name = Name(entity = "core/layout", simple = "LayoutSizing"))
    return listOf(
        Field(
            name = "min",
            type = sizing,
            isRequired = true,
        ),
        Field(
            name = "max",
            type = sizing,
            isRequired = true,
            notLessThan = "min",
        ),
    )
}

internal fun makeMinFields(): List<Field> {
    return listOf(
        Field(
            name = Constructs.VALUE,
            type = TypeUse.Primitive(kind = Constructs.INTEGER),
            isRequired = true,
            bounds = Bounds(min = 0.0),
        ),
    )
}

internal fun makeFractionFields(): List<Field> {
    return listOf(
        Field(
            name = "fraction",
            type = TypeUse.Primitive(kind = Constructs.FLOAT),
            isRequired = false,
            bounds = Bounds(exclusiveMin = 0.0, max = 1.0),
        ),
    )
}

internal fun makePrimitiveOrderFields(): List<Field> {
    val integer = TypeUse.Primitive(kind = Constructs.INTEGER)
    return listOf(
        Field(
            name = "low",
            type = integer,
            isRequired = true,
        ),
        Field(
            name = "high",
            type = integer,
            isRequired = true,
            notLessThan = "low",
        ),
    )
}

internal fun makeSizeName(): Name {
    return Name(entity = "foundation/size", simple = "Size")
}

internal fun makeSharedOrderFields(): List<Field> {
    val size = TypeUse.Declared(name = makeSizeName())
    return listOf(
        Field(
            name = "min",
            type = size,
            isRequired = true,
        ),
        Field(
            name = "max",
            type = size,
            isRequired = false,
            notLessThan = "min",
        ),
    )
}

internal fun makeMaxLinesName(): Name {
    return Name(entity = "components/text", simple = "MaxLines")
}

internal fun makeVariantOrderFields(): List<Field> {
    val lines = TypeUse.Declared(name = makeMaxLinesName())
    return listOf(
        Field(
            name = "min",
            type = lines,
            isRequired = true,
        ),
        Field(
            name = "max",
            type = lines,
            isRequired = true,
            notLessThan = "min",
        ),
    )
}

internal fun makeOrderDeclarations(): Map<Name, Declaration> {
    val count = Variant.Data(
        name = "count",
        fields = listOf(
            Field(
                name = Constructs.VALUE,
                type = TypeUse.Primitive(kind = Constructs.INTEGER),
                isRequired = true,
            ),
        ),
    )
    return mapOf(
        makeSizeName() to Declaration.UnionType(
            name = makeSizeName(),
            variants = emptyList(),
            shared = TypeUse.Primitive(kind = Constructs.INTEGER),
        ),
        makeMaxLinesName() to Declaration.UnionType(
            name = makeMaxLinesName(),
            variants = listOf(count, Variant.Empty(name = "unlimited")),
        ),
    )
}
