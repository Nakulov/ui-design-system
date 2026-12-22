package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.Bounds
import io.github.nakulov.uidesign.generator.linking.COMPONENT_ENTITY
import io.github.nakulov.uidesign.generator.linking.COMPONENT_TYPE
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Field
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.linking.TypeUse
import io.github.nakulov.uidesign.generator.linking.Value
import io.github.nakulov.uidesign.generator.linking.Variant
import io.github.nakulov.uidesign.generator.reading.Constructs
import kotlinx.serialization.json.JsonPrimitive

const val COUNT_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.text

import kotlin.jvm.JvmInline
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@JvmInline
@Serializable
public value class Count(
    @SerialName("value")
    public val `value`: Int,
) {
    init {
        require(`value` >= 1) { "value: меньше 1" }
    }
}
"""
const val SIZING_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.layout

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class LayoutSizing {
    @SerialName("hug")
    Hug,
    @SerialName("fill")
    Fill,
}
"""
const val SPACING_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.foundation.spacing

import kotlinx.serialization.SerialName

public sealed interface Spacing {
    public val `value`: Int

    public data object Zero : Spacing {
        override val `value`: Int = 0
    }

    public data class Custom(
        @SerialName("value")
        override val `value`: Int,
    ) : Spacing {
        init {
            require(`value` >= 0) { "value: меньше 0" }
        }
    }
}
"""
const val TINT_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.foundation.colorrole

import io.github.nakulov.uidesign.runtime.ColorValue

public interface Tint {
    public val name: String

    public val `value`: ColorValue

    public data class Custom(
        override val `value`: ColorValue,
    ) : Tint {
        override val name: String = "custom"
    }
}
"""
const val BOX_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.components.box

import io.github.nakulov.uidesign.core.component.Component
import io.github.nakulov.uidesign.core.component.ComponentId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("Box")
public data class Box(
    @SerialName("id")
    override val id: ComponentId? = null,
    @SerialName("width")
    public val width: Int,
    @SerialName("enabled")
    public val enabled: Boolean = true,
) : Component {
    init {
        require(width >= 0) { "width: меньше 0" }
    }
}
"""
const val COMPONENT_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

public interface Component {
    public val id: ComponentId?
}
"""
const val WEIGHT_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.text

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class Weight(
    public val `value`: Int,
) {
    @SerialName("regular")
    Regular(`value` = 400),
    @SerialName("bold")
    Bold(`value` = 700),
    ;
}
"""
const val DIVIDER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.components.divider

import kotlinx.serialization.Serializable

@Serializable
public data object Divider
"""
const val FEED_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.components.feed

import io.github.nakulov.uidesign.components.banner.Banner
import io.github.nakulov.uidesign.core.component.Component
import io.github.nakulov.uidesign.runtime.Payload
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Feed<T : Component>(
    @SerialName("items")
    public val items: List<T>,
    @SerialName("tags")
    public val tags: Set<String>,
    @SerialName("payload")
    public val payload: Payload? = null,
    @SerialName("banner")
    public val banner: Banner<out Component>? = null,
)
"""

internal fun makeComponentDeclaration(): Declaration {
    return Declaration.BaseType(
        name = Name(entity = COMPONENT_ENTITY, simple = COMPONENT_TYPE),
        fields = listOf(
            Field(
                name = "id",
                type = TypeUse.Declared(name = Name(entity = COMPONENT_ENTITY, simple = "ComponentId")),
                isRequired = false,
            ),
        ),
    )
}

internal fun makeComponentFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/component/Component.kt", text = COMPONENT_TEXT)
}

internal fun makeWeightDeclaration(): Declaration {
    return Declaration.EnumType(
        name = Name(entity = "core/text", simple = "Weight"),
        entries = listOf(
            Variant.Empty(
                name = "regular",
                value = Value.Literal(kind = Constructs.INTEGER, json = JsonPrimitive(value = 400)),
            ),
            Variant.Empty(
                name = "bold",
                value = Value.Literal(kind = Constructs.INTEGER, json = JsonPrimitive(value = 700)),
            ),
        ),
        valueType = TypeUse.Primitive(kind = Constructs.INTEGER),
    )
}

internal fun makeWeightFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/text/Weight.kt", text = WEIGHT_TEXT)
}

internal fun makeDividerDeclaration(): Declaration {
    return Declaration.ObjectType(
        name = Name(entity = "components/divider", simple = "Divider"),
        fields = emptyList(),
    )
}

internal fun makeDividerFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/components/divider/Divider.kt", text = DIVIDER_TEXT)
}

internal fun makeFeedDeclaration(): Declaration {
    val component = Name(entity = COMPONENT_ENTITY, simple = COMPONENT_TYPE)
    val banner = Name(entity = "components/banner", simple = "Banner")
    return Declaration.ObjectType(
        name = Name(entity = "components/feed", simple = "Feed"),
        fields = listOf(
            Field(
                name = "items",
                type = TypeUse.Items(item = TypeUse.Parameter, isUnique = false),
                isRequired = true,
            ),
            Field(
                name = "tags",
                type = TypeUse.Items(item = TypeUse.Primitive(kind = Constructs.STRING), isUnique = true),
                isRequired = true,
            ),
            Field(
                name = "payload",
                type = TypeUse.Primitive(kind = Constructs.PAYLOAD),
                isRequired = false,
            ),
            Field(
                name = "banner",
                type = TypeUse.Declared(name = banner, bound = component),
                isRequired = false,
            ),
        ),
        bound = component,
    )
}

internal fun makeFeedFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/components/feed/Feed.kt", text = FEED_TEXT)
}

internal fun makeCountDeclaration(): Declaration {
    return Declaration.NamedType(
        name = Name(entity = "core/text", simple = "Count"),
        kind = Constructs.INTEGER,
        bounds = Bounds(min = 1.0),
    )
}

internal fun makeCountFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/text/Count.kt", text = COUNT_TEXT)
}

internal fun makeSizingDeclaration(): Declaration {
    return Declaration.EnumType(
        name = Name(entity = "core/layout", simple = "LayoutSizing"),
        entries = listOf(Variant.Empty(name = "hug"), Variant.Empty(name = "fill")),
    )
}

internal fun makeSizingFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/layout/LayoutSizing.kt", text = SIZING_TEXT)
}

internal fun makeSpacingDeclaration(): Declaration {
    val integer = TypeUse.Primitive(kind = Constructs.INTEGER)
    val custom = Field(
        name = Constructs.VALUE,
        type = integer,
        isRequired = true,
        bounds = Bounds(min = 0.0),
        isOverride = true,
    )
    return Declaration.UnionType(
        name = Name(entity = "foundation/spacing", simple = "Spacing"),
        variants = listOf(
            Variant.Empty(
                name = "zero",
                value = Value.Literal(kind = Constructs.INTEGER, json = JsonPrimitive(value = 0)),
            ),
            Variant.Data(name = Constructs.CUSTOM, fields = listOf(custom)),
        ),
        shared = integer,
    )
}

internal fun makeSpacingFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/foundation/spacing/Spacing.kt", text = SPACING_TEXT)
}

internal fun makeTintDeclaration(): Declaration {
    return Declaration.RoleType(
        name = Name(entity = "foundation/colorRole", simple = "Tint"),
        valueType = TypeUse.Primitive(kind = Constructs.COLOR),
        isCustom = true,
    )
}

internal fun makeTintFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/foundation/colorrole/Tint.kt", text = TINT_TEXT)
}

internal fun makeBoxDeclaration(): Declaration {
    val component = Name(entity = COMPONENT_ENTITY, simple = COMPONENT_TYPE)
    return Declaration.ObjectType(
        name = Name(entity = "components/box", simple = "Box"),
        fields = listOf(
            Field(
                name = "id",
                type = TypeUse.Declared(name = Name(entity = COMPONENT_ENTITY, simple = "ComponentId")),
                isRequired = false,
                isOverride = true,
            ),
            Field(
                name = "width",
                type = TypeUse.Primitive(kind = Constructs.INTEGER),
                isRequired = true,
                bounds = Bounds(min = 0.0),
            ),
            Field(
                name = "enabled",
                type = TypeUse.Primitive(kind = Constructs.BOOLEAN),
                isRequired = true,
                default = Value.Literal(kind = Constructs.BOOLEAN, json = JsonPrimitive(value = true)),
            ),
        ),
        parent = component,
    )
}

internal fun makeBoxFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/components/box/Box.kt", text = BOX_TEXT)
}
