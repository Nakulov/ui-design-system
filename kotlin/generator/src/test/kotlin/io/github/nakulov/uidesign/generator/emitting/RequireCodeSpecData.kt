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
const val SHARED_ORDER_CODE = "require((max?.value\n    ?.toDouble() ?: Double.POSITIVE_INFINITY) >= min.value\n" +
    "    .toDouble()) { \"max: меньше min\" }\n"
const val VARIANT_ORDER_CODE = "require(((max as? io.github.nakulov.uidesign.components.text.MaxLines.Count)" +
    "?.value\n    ?.toDouble() ?: Double.POSITIVE_INFINITY) >= ((min as? " +
    "io.github.nakulov.uidesign.components.text.MaxLines.Count)?.value\n    ?.toDouble() ?: " +
    "Double.NEGATIVE_INFINITY)) { \"max: меньше min\" }\n"
const val FRACTION_MIN_CODE = "require(ratio >= RATIO_MIN) { \"ratio: меньше 0.5\" }\n"
const val NAMED_ORDER_CODE =
    "require(high.value\n    .toDouble() >= low.value\n    .toDouble()) { \"high: меньше low\" }\n"
const val OPTIONAL_ORDER_CODE =
    "require((high?.toDouble() ?: Double.POSITIVE_INFINITY) >= low.toDouble()) { \"high: меньше low\" }\n"
const val SEVERAL_VARIANTS_ORDER_CODE = "require(((max as? io.github.nakulov.uidesign.components.text.Length.Count)" +
    "?.value\n    ?.toDouble() ?: (max as? io.github.nakulov.uidesign.components.text.Length.Share)?.value\n" +
    "    ?.value\n    ?.toDouble() ?: (max as? io.github.nakulov.uidesign.components.text.Length.Box)?.value\n" +
    "    ?.toDouble() ?: Double.POSITIVE_INFINITY) >= min.toDouble()) { \"max: меньше min\" }\n"
const val NO_NUMBER_MESSAGE = "max: notLessThan у oneOf «components/text/Label» без числового варианта"
const val SAME_IMPLEMENTATION_CODE =
    "require(pressed::class == default::class) { \"pressed: другая реализация, чем default\" }\n"
const val NOT_EMPTY_CODE = "require(items == null || items.isNotEmpty()) { \"items: пустой массив\" }\n"
const val NO_CHECK_CODE = ""

internal fun makeNamedOrderFields(): List<Field> {
    val count = TypeUse.Declared(name = makeCountName())
    return listOf(
        Field(
            name = "low",
            type = count,
            isRequired = true,
        ),
        Field(
            name = "high",
            type = count,
            isRequired = true,
            notLessThan = "low",
        ),
    )
}

internal fun makeOptionalOrderFields(): List<Field> {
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
            isRequired = false,
            notLessThan = "low",
        ),
    )
}

internal fun makeSeveralVariantsOrderFields(): List<Field> {
    return listOf(
        Field(
            name = "min",
            type = TypeUse.Primitive(kind = Constructs.INTEGER),
            isRequired = true,
        ),
        Field(
            name = "max",
            type = TypeUse.Declared(name = makeLengthName()),
            isRequired = true,
            notLessThan = "min",
        ),
    )
}

internal fun makeNoNumberVariantOrderFields(): List<Field> {
    val label = TypeUse.Declared(name = makeLabelName())
    return listOf(
        Field(
            name = "min",
            type = label,
            isRequired = true,
        ),
        Field(
            name = "max",
            type = label,
            isRequired = true,
            notLessThan = "min",
        ),
    )
}

internal fun makeStatesFields(): List<Field> {
    return listOf(
        Field(
            name = "default",
            type = TypeUse.Parameter,
            isRequired = true,
        ),
        Field(
            name = "pressed",
            type = TypeUse.Parameter,
            isRequired = true,
            defaultsTo = "default",
        ),
    )
}

internal fun makeOptionalItemsFields(): List<Field> {
    return listOf(
        Field(
            name = "items",
            type = TypeUse.Items(item = TypeUse.Primitive(kind = Constructs.STRING), isUnique = false),
            isRequired = false,
        ),
    )
}

internal fun makeRequiredItemsFields(): List<Field> {
    return listOf(
        Field(
            name = "items",
            type = TypeUse.Items(item = TypeUse.Primitive(kind = Constructs.STRING), isUnique = false),
            isRequired = true,
        ),
    )
}

private fun makeCountName(): Name {
    return Name(directory = "core/text", simple = "Count")
}

private fun makeLengthName(): Name {
    return Name(directory = "components/text", simple = "Length")
}

private fun makeLabelName(): Name {
    return Name(directory = "components/text", simple = "Label")
}

// Число несут: вариант-число, вариант именованного типа над числом и вариант-объект со свойством `value`.
private fun makeLengthDeclaration(): Declaration {
    val number = Field(
        name = Constructs.VALUE,
        type = TypeUse.Primitive(kind = Constructs.INTEGER),
        isRequired = true,
    )
    val share = Field(
        name = Constructs.VALUE,
        type = TypeUse.Declared(name = makeCountName()),
        isRequired = true,
    )
    val unit = Field(
        name = "unit",
        type = TypeUse.Primitive(kind = Constructs.STRING),
        isRequired = true,
    )
    return Declaration.UnionType(
        name = makeLengthName(),
        variants = listOf(
            Variant.Data(name = "count", fields = listOf(number)),
            Variant.Data(name = "share", fields = listOf(share)),
            Variant.Data(name = "box", fields = listOf(number, unit)),
            Variant.Empty(name = "unlimited"),
        ),
    )
}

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
    val sizing = TypeUse.Declared(name = Name(directory = "core/layout", simple = "LayoutSizing"))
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
    return Name(directory = "foundation/size", simple = "Size")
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
    return Name(directory = "components/text", simple = "MaxLines")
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
        makeCountName() to Declaration.NamedType(
            name = makeCountName(),
            kind = Constructs.INTEGER,
            bounds = Bounds(),
        ),
        makeLengthName() to makeLengthDeclaration(),
        makeLabelName() to Declaration.UnionType(
            name = makeLabelName(),
            variants = listOf(Variant.Empty(name = "none")),
        ),
    )
}
