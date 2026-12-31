package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.CodeBlock
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.linking.TypeUse
import io.github.nakulov.uidesign.generator.linking.Value
import io.github.nakulov.uidesign.generator.reading.Constructs
import kotlinx.serialization.json.JsonPrimitive

const val OUTPUT_PACKAGE = "io.github.nakulov.uidesign"
const val COLOR_ROLE_ENTITY = "foundation/color"
const val PADDING_CODE = "io.github.nakulov.uidesign.core.padding.Padding.All(`value` = " +
    "io.github.nakulov.uidesign.foundation.spacing.Spacing.Zero)"
const val TRANSLUCENT_CODE = "io.github.nakulov.uidesign.runtime.ColorValue(argb = 0x141E2B44L)"
const val OPAQUE_CODE = "io.github.nakulov.uidesign.runtime.ColorValue(argb = 0xFFC9A227L)"
const val PLAIN_CODE = "io.github.nakulov.uidesign.core.appearance.Appearance.Plain()"
const val CLIPPED_CODE = "io.github.nakulov.uidesign.core.appearance.Appearance.Plain(isClip = true)"
const val OUTLINED_CODE = "io.github.nakulov.uidesign.core.appearance.Appearance.Plain(\n  top = 1,\n" +
    "  side = 2,\n  bottom = 3,\n)"
const val SHADOW_CODE = "io.github.nakulov.uidesign.foundation.color.ColorRoleCustom(\n  `value` = " +
    "io.github.nakulov.uidesign.foundation.color.ThemedColor(" +
    "light = io.github.nakulov.uidesign.runtime.ColorValue(argb = 0x141E2B44L), " +
    "dark = io.github.nakulov.uidesign.runtime.ColorValue(argb = 0x141E2B44L)),\n)"

// `CodeBlock` равен другому по тексту: `equals` KotlinPoet сравнивает `toString`.
fun makeCode(text: String): CodeBlock {
    return CodeBlock.of(text)
}

internal fun makeLiteral(kind: String, json: JsonPrimitive): Value {
    return Value.Literal(kind = kind, json = json)
}

internal fun makeSpacingZero(): Value {
    return Value.Single(
        type = TypeUse.Declared(name = Name(entity = "foundation/spacing", simple = "Spacing"), variant = "zero"),
    )
}

internal fun makePaddingValue(): Value {
    return Value.Construct(
        type = TypeUse.Declared(name = Name(entity = "core/padding", simple = "Padding"), variant = "all"),
        arguments = listOf(Constructs.VALUE to makeSpacingZero()),
    )
}

internal fun makePlainValue(): Value {
    return makeAppearanceValue(arguments = emptyList())
}

internal fun makeClippedValue(): Value {
    return makeAppearanceValue(
        arguments = listOf("clip" to makeLiteral(Constructs.BOOLEAN, JsonPrimitive(value = true))),
    )
}

internal fun makeOutlinedValue(): Value {
    return makeAppearanceValue(
        arguments = listOf(
            "top" to makeLiteral(Constructs.INTEGER, JsonPrimitive(value = 1)),
            "side" to makeLiteral(Constructs.INTEGER, JsonPrimitive(value = 2)),
            "bottom" to makeLiteral(Constructs.INTEGER, JsonPrimitive(value = 3)),
        ),
    )
}

internal fun makeShadowValue(): Value {
    val color = makeLiteral(Constructs.COLOR, JsonPrimitive(value = "#1E2B4414"))
    val themed = Value.Construct(
        type = TypeUse.Declared(name = Name(entity = COLOR_ROLE_ENTITY, simple = "ThemedColor")),
        arguments = listOf("light" to color, "dark" to color),
    )
    return Value.Construct(
        type = TypeUse.Declared(name = Name(entity = COLOR_ROLE_ENTITY, simple = "ColorRoleCustom")),
        arguments = listOf(Constructs.VALUE to themed),
    )
}

private fun makeAppearanceValue(arguments: List<Pair<String, Value>>): Value {
    return Value.Construct(
        type = TypeUse.Declared(name = Name(entity = "core/appearance", simple = "Appearance"), variant = "plain"),
        arguments = arguments,
    )
}
