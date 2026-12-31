package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.Bounds
import io.github.nakulov.uidesign.generator.linking.COMPONENT_ENTITY
import io.github.nakulov.uidesign.generator.linking.COMPONENT_TYPE
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Documentation
import io.github.nakulov.uidesign.generator.linking.FIGMA
import io.github.nakulov.uidesign.generator.linking.Field
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.linking.RELEASED
import io.github.nakulov.uidesign.generator.linking.RELEASE_VERSION
import io.github.nakulov.uidesign.generator.linking.Release
import io.github.nakulov.uidesign.generator.linking.TypeUse
import io.github.nakulov.uidesign.generator.linking.Value
import io.github.nakulov.uidesign.generator.linking.Variant
import io.github.nakulov.uidesign.generator.reading.Constructs
import kotlinx.serialization.json.JsonPrimitive

const val SIZE_FIXED_VARIANT = "fixed"
const val ENABLED_FIELD = "enabled"
const val ENTRY_PATH = "io/github/nakulov/uidesign/UiDesignJson.kt"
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
const val PERCENT_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.text

import kotlin.jvm.JvmInline
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val VALUE_MAX: Int = 100

@JvmInline
@Serializable
public value class Percent(
    @SerialName("value")
    public val `value`: Int,
) {
    init {
        require(`value` >= 0) { "value: меньше 0" }
        require(`value` <= VALUE_MAX) { "value: больше 100" }
    }
}
"""
const val GRID_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.grid

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val COLUMNS_MAX: Int = 3

private const val RATIO_EXCLUSIVE_MIN: Float = 0.5f

@Serializable
public data class Grid(
    @SerialName("offset")
    public val offset: Int,
    @SerialName("columns")
    public val columns: Int,
    @SerialName("ratio")
    public val ratio: Float? = null,
) {
    init {
        require(offset >= -1) { "offset: меньше -1" }
        require(columns >= 2) { "columns: меньше 2" }
        require(columns <= COLUMNS_MAX) { "columns: больше 3" }
        require(ratio == null || ratio > RATIO_EXCLUSIVE_MIN) { "ratio: должно быть больше 0.5" }
    }
}
"""
const val PERIOD_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.period

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val DAY_VALUE_MAX: Int = 31

private const val WORK_HOUR_VALUE_MAX: Int = 24

@Serializable(with = PeriodSerializer::class)
public sealed interface Period {
    @Serializable
    public data class Day(
        @SerialName("value")
        public val `value`: Int,
    ) : Period {
        init {
            require(`value` <= DAY_VALUE_MAX) { "value: больше 31" }
        }
    }

    @Serializable
    public data class WorkHour(
        @SerialName("value")
        public val `value`: Int,
    ) : Period {
        init {
            require(`value` <= WORK_HOUR_VALUE_MAX) { "value: больше 24" }
        }
    }
}
"""
const val PERIOD_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.period

import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
import io.github.nakulov.uidesign.runtime.json.OneOfVariant
import kotlinx.serialization.serializer

public object PeriodSerializer : OneOfSerializer<Period>(
    serialName = "core/period/Period",
    variants = listOf(
        OneOfVariant.Data(
            name = "day",
            type = Period.Day::class,
            serializer = serializer<Period.Day>(),
        ),
        OneOfVariant.Data(
            name = "workHour",
            type = Period.WorkHour::class,
            serializer = serializer<Period.WorkHour>(),
        ),
    ),
)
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
import kotlinx.serialization.Serializable

@Serializable(with = SpacingSerializer::class)
public sealed interface Spacing {
    public val `value`: Int

    public data object Zero : Spacing {
        override val `value`: Int = 0
    }

    @Serializable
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
const val MARK_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.mark

import kotlinx.serialization.Serializable

@Serializable(with = MarkSerializer::class)
public sealed interface Mark {
    @Serializable
    public data object Blank : Mark
}
"""
const val MARK_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.mark

import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
import io.github.nakulov.uidesign.runtime.json.OneOfVariant
import kotlinx.serialization.serializer

public object MarkSerializer : OneOfSerializer<Mark>(
    serialName = "core/mark/Mark",
    variants = listOf(
        OneOfVariant.Data(
            name = "blank",
            type = Mark.Blank::class,
            serializer = serializer<Mark.Blank>(),
        ),
    ),
)
"""
const val DEFINITION_MARK_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.mark.definitions

import kotlinx.serialization.Serializable

@Serializable(with = MarkSerializer::class)
public sealed interface Mark {
    @Serializable
    public data object Blank : Mark
}
"""
const val DEFINITION_MARK_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.mark.definitions

import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
import io.github.nakulov.uidesign.runtime.json.OneOfVariant
import kotlinx.serialization.serializer

public object MarkSerializer : OneOfSerializer<Mark>(
    serialName = "core/mark/definitions/Mark",
    variants = listOf(
        OneOfVariant.Data(
            name = "blank",
            type = Mark.Blank::class,
            serializer = serializer<Mark.Blank>(),
        ),
    ),
)
"""
const val GESTURE_ENTITY = "core/gesture"
const val GESTURE_TYPE = "Gesture"
const val TILE_ENTITY = "components/tile"
const val TILE_GESTURE_TYPE = "TileGesture"
const val TAP = "tap"
const val HOLD = "hold"
const val GESTURE_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.gesture

import io.github.nakulov.uidesign.runtime.Payload

public interface Gesture {
    public val payload: Payload
}
"""
const val GESTURE_TAP_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.gesture

public interface GestureTap : Gesture
"""
const val GESTURE_HOLD_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.gesture

public interface GestureHold : Gesture
"""
const val TILE_GESTURE_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.components.tile

import io.github.nakulov.uidesign.core.gesture.Gesture
import io.github.nakulov.uidesign.core.gesture.GestureTap
import io.github.nakulov.uidesign.runtime.Payload
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable(with = TileGestureSerializer::class)
public sealed interface TileGesture : Gesture {
    @Serializable
    public data class Tap(
        @SerialName("payload")
        override val payload: Payload,
    ) : TileGesture,
        GestureTap
}
"""
const val TILE_GESTURE_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.components.tile

import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
import io.github.nakulov.uidesign.runtime.json.OneOfVariant
import kotlinx.serialization.serializer

public object TileGestureSerializer : OneOfSerializer<TileGesture>(
    serialName = "components/tile/TileGesture",
    variants = listOf(
        OneOfVariant.Data(
            name = "tap",
            type = TileGesture.Tap::class,
            serializer = serializer<TileGesture.Tap>(),
        ),
    ),
)
"""
const val DOT_GESTURE_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.components.dot

import io.github.nakulov.uidesign.core.gesture.Gesture
import kotlinx.serialization.Serializable

@Serializable(with = DotGestureSerializer::class)
public sealed interface DotGesture : Gesture
"""
const val DOT_GESTURE_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.components.dot

import io.github.nakulov.uidesign.runtime.json.OneOfSerializer

public object DotGestureSerializer : OneOfSerializer<DotGesture>(
    serialName = "components/dot/DotGesture",
    variants = emptyList(),
)
"""
const val TILE_INTERACTION_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.components.tile

import io.github.nakulov.uidesign.runtime.Interaction

public sealed interface TileInteraction : Interaction {
    public data class Tap(
        override val event: TileGesture.Tap,
        public val `value`: String,
    ) : TileInteraction

    public data class Hold(
        override val event: TileGesture.Hold,
    ) : TileInteraction
}
"""
const val SWITCH_ENTITY = "components/switch"
const val SWITCH_INTERACTION_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.components.switch

import io.github.nakulov.uidesign.runtime.Interaction

public sealed interface SwitchInteraction : Interaction {
    public data class Tap(
        override val event: SwitchGesture.Tap,
        public val isValue: Boolean,
    ) : SwitchInteraction
}
"""
const val SHADE_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.foundation.color

import io.github.nakulov.uidesign.runtime.ColorValue
import io.github.nakulov.uidesign.runtime.Role
import kotlinx.serialization.Serializable

@Serializable(with = ShadeSerializer::class)
public interface Shade : Role {
    public val `value`: ColorValue
}
"""
const val SHADE_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.foundation.color

import io.github.nakulov.uidesign.runtime.json.RoleSerializer

public object ShadeSerializer : RoleSerializer<Shade>(serialName = "foundation/color/Shade", roleClass = Shade::class)
"""
const val SHADE_REGISTRATION_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.foundation.color

import io.github.nakulov.uidesign.runtime.json.UiDesignJsonBuilder

public fun UiDesignJsonBuilder.shades(vararg roles: Shade) {
    roles(
        type = Shade::class,
        scale = "foundation/color/Shade",
        roles = roles.toList(),
    )
}
"""
const val TINT_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.foundation.color

import io.github.nakulov.uidesign.runtime.ColorValue
import io.github.nakulov.uidesign.runtime.Role
import kotlinx.serialization.Serializable

@Serializable(with = TintSerializer::class)
public interface Tint : Role {
    public val `value`: ColorValue
}
"""
const val TINT_CUSTOM_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.foundation.color

import io.github.nakulov.uidesign.runtime.ColorValue

public data class TintCustom(
    override val `value`: ColorValue,
) : Tint {
    override val name: String = "custom"
}
"""
const val SPACING_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.foundation.spacing

import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
import io.github.nakulov.uidesign.runtime.json.OneOfVariant
import kotlinx.serialization.serializer

public object SpacingSerializer : OneOfSerializer<Spacing>(
    serialName = "foundation/spacing/Spacing",
    variants = listOf(
        OneOfVariant.Empty(name = "zero", value = Spacing.Zero),
        OneOfVariant.Data(
            name = "custom",
            type = Spacing.Custom::class,
            serializer = serializer<Spacing.Custom>(),
        ),
    ),
)
"""
const val TINT_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.foundation.color

import io.github.nakulov.uidesign.runtime.json.RoleSerializer

public object TintSerializer : RoleSerializer<Tint>(serialName = "foundation/color/Tint", roleClass = Tint::class)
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
    @SerialName("width")
    public val width: Int,
    @SerialName("enabled")
    public val isEnabled: Boolean = true,
    @SerialName("id")
    override val id: ComponentId? = null,
) : Component {
    init {
        require(width >= 0) { "width: меньше 0" }
    }
}
"""
const val COMPONENT_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import kotlinx.serialization.Serializable

@Serializable(with = ComponentSerializer::class)
public interface Component {
    public val id: ComponentId?
}
"""
const val COMPONENT_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import io.github.nakulov.uidesign.runtime.json.BaseSerializer

public object ComponentSerializer : BaseSerializer<Component>(serialName = "core/component/Component", baseClass = Component::class)
"""
const val SLOT_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.slot

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Slot(
    @SerialName("enabled")
    public val isEnabled: Boolean,
    @SerialName("focused")
    public val isFocused: Boolean = isEnabled,
)
"""
const val TOGGLE_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.toggle

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable(with = ToggleSerializer::class)
public sealed interface Toggle {
    public data class Fixed(
        @SerialName("value")
        public val isValue: Boolean,
    ) : Toggle
}
"""
const val TOGGLE_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.toggle

import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
import io.github.nakulov.uidesign.runtime.json.OneOfVariant
import kotlinx.serialization.serializer

public object ToggleSerializer : OneOfSerializer<Toggle>(
    serialName = "core/toggle/Toggle",
    variants = listOf(
        OneOfVariant.Value(
            name = "fixed",
            type = Toggle.Fixed::class,
            serializer = serializer<Boolean>(),
            variantFunction = { value -> Toggle.Fixed(isValue = value) },
            valueFunction = { variant -> variant.isValue },
        ),
    ),
)
"""
const val SIZE_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.size

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable(with = SizeSerializer::class)
public sealed interface Size {
    public data object Hug : Size

    public data class Fixed(
        @SerialName("value")
        public val `value`: Int,
    ) : Size
}
"""
const val SIZE_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.size

import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
import io.github.nakulov.uidesign.runtime.json.OneOfVariant
import kotlinx.serialization.serializer

public object SizeSerializer : OneOfSerializer<Size>(
    serialName = "core/size/Size",
    variants = listOf(
        OneOfVariant.Empty(name = "hug", value = Size.Hug),
        OneOfVariant.Value(
            name = "fixed",
            type = Size.Fixed::class,
            serializer = serializer<Int>(),
            variantFunction = { value -> Size.Fixed(value = value) },
            valueFunction = { variant -> variant.value },
        ),
    ),
)
"""
const val SIZE_FIXED_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.size

import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
import io.github.nakulov.uidesign.runtime.json.OneOfVariant
import kotlinx.serialization.serializer

public object SizeFixedSerializer : OneOfSerializer<Size.Fixed>(
    serialName = "core/size/Size",
    variants = listOf(
        OneOfVariant.Value(
            name = "fixed",
            type = Size.Fixed::class,
            serializer = serializer<Int>(),
            variantFunction = { value -> Size.Fixed(value = value) },
            valueFunction = { variant -> variant.value },
        ),
    ),
)
"""
const val FRAME_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.frame

import io.github.nakulov.uidesign.core.size.Size
import io.github.nakulov.uidesign.core.size.SizeFixedSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Frame(
    @SerialName("size")
    @Serializable(with = SizeFixedSerializer::class)
    public val size: Size.Fixed,
)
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
import io.github.nakulov.uidesign.runtime.json.UniqueVariantsSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public data class Feed<T : Component>(
    @SerialName("items")
    public val items: List<T>,
    @SerialName("tags")
    @Serializable(with = UniqueVariantsSerializer::class)
    public val tags: Set<String>,
    @SerialName("payload")
    public val payload: Payload? = null,
    @SerialName("banner")
    public val banner: Banner<out Component>? = null,
)
"""
const val NOTE_DESCRIPTION = "Заметка · за ${'$'}5 в \"\"\"кавычках\"\"\""
const val NOTE_BEHAVIOR = "### Цена\n\nПоказывает ${'$'}5 · 100 % в \"\"\"кавычках\"\"\"."
const val TITLE_DESCRIPTION = "Текст заметки: одна строка без переносов и разметки. Длинный текст обрезается " +
    "многоточием в конце строки"
const val NOTE_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.components.note

import io.github.nakulov.uidesign.runtime.documentation.Documentation
import io.github.nakulov.uidesign.runtime.documentation.Platform
import io.github.nakulov.uidesign.runtime.documentation.Release
import io.github.nakulov.uidesign.runtime.documentation.ReleaseStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Documentation(
    description = "Заметка · за ${'$'}{'${'$'}'}5 в \"\"\"кавычках\"\"\"",
    behavior = ${"\"\"\""}
    ### Цена

    Показывает ${'$'}{'${'$'}'}5 ${'$'}{'\u00B7'} 100 % в ${'$'}{"\"\"\""}кавычках${'$'}{"\"\"\""}.
    ${"\"\"\""},
)
@Serializable
public data class Note(
    @Documentation(
        description = "Текст заметки: одна строка без переносов и разметки. Длинный текст обрезается " +
        "многоточием в конце строки",
    )
    @Release(
        platform = Platform.ANDROID,
        status = ReleaseStatus.RELEASED,
        version = "1.5",
    )
    @Release(platform = Platform.FIGMA, status = ReleaseStatus.WILL_NOT_BE_RELEASED)
    @SerialName("title")
    public val title: String,
)
"""
const val EXACT_DESCRIPTION =
    "Подпись ровно на пороге: восемьдесят восемь знаков, поэтому остаётся одной частью строки"
const val EXCEEDED_DESCRIPTION =
    "Подпись длиннее порога на один символ: последнее слово переходит в следующую часть текста"
const val FULL_PART_DESCRIPTION =
    "Первая часть занимает весь порог, а пробел после неё остаётся в конце этой же части слов и не теряется"
const val LONG_WORD_DESCRIPTION = "Адрес: " +
    "https://example.com/ui-design-system/components/caption/definitions/CaptionPlacementAndAlignment.html " +
    "открывает описание"
const val CAPTION_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.caption

import io.github.nakulov.uidesign.runtime.documentation.Documentation
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class Caption {
    @Documentation(description = "Подпись ровно на пороге: восемьдесят восемь знаков, поэтому остаётся одной частью строки")
    @SerialName("exact")
    Exact,
    @Documentation(
        description = "Подпись длиннее порога на один символ: последнее слово переходит в следующую часть " +
        "текста",
    )
    @SerialName("exceeded")
    Exceeded,
    @Documentation(
        description = "Первая часть занимает весь порог, а пробел после неё остаётся в конце этой же части слов " +
        "и не теряется",
    )
    @SerialName("fullPart")
    FullPart,
    @Documentation(
        description = "Адрес: " +
        "https://example.com/ui-design-system/components/caption/definitions/CaptionPlacementAndAlignment.html " +
        "открывает описание",
    )
    @SerialName("longWord")
    LongWord,
}
"""
const val SHAPE_ENTITY = "core/shape"
const val ROUND_VARIANT = "round"
const val ROUND_DESCRIPTION = "Без углов"
const val SHAPE_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.shape

import io.github.nakulov.uidesign.runtime.documentation.Documentation
import kotlinx.serialization.Serializable

@Serializable(with = ShapeSerializer::class)
public sealed interface Shape {
    @Documentation(description = "Без углов")
    public data object Round : Shape
}
"""
const val SHAPE_SERIALIZER_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.shape

import io.github.nakulov.uidesign.runtime.json.OneOfSerializer
import io.github.nakulov.uidesign.runtime.json.OneOfVariant

public object ShapeSerializer : OneOfSerializer<Shape>(
    serialName = "core/shape/Shape",
    variants = listOf(
        OneOfVariant.Empty(name = "round", value = Shape.Round),
    ),
)
"""
const val SIDE_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.shape

import io.github.nakulov.uidesign.runtime.documentation.Documentation
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
public enum class Side {
    @Documentation(description = "Без углов")
    @SerialName("round")
    Round,
}
"""
const val SIGNAL_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.shape

public interface Signal
"""
const val SIGNAL_ROUND_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.shape

import io.github.nakulov.uidesign.runtime.documentation.Documentation

@Documentation(description = "Без углов")
public interface SignalRound : Signal
"""
const val ENTRY_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign

import io.github.nakulov.uidesign.runtime.json.UiDesignJsonBuilder
import kotlinx.serialization.json.Json

/**
 * Json моделей дизайн-системы: реализации библиотеки уже зарегистрированы, продукт добавляет
 * свои в [configureConsumer] — `component<…>()`, роли шкал, `payload<…>()`. Повтор регистрации —
 * [IllegalArgumentException]; ошибки разбора и записи — `SerializationException`, наследник
 * [IllegalArgumentException].
 */
public object UiDesignJson {
    public operator fun invoke(configureConsumer: UiDesignJsonBuilder.() -> Unit = {}): Json {
        val builder = UiDesignJsonBuilder()
        configureConsumer(builder)
        return builder.build()
    }
}
"""
const val BOX_ENTRY_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign

import io.github.nakulov.uidesign.components.box.Box
import io.github.nakulov.uidesign.core.component.component
import io.github.nakulov.uidesign.runtime.json.UiDesignJsonBuilder
import kotlinx.serialization.json.Json

/**
 * Json моделей дизайн-системы: реализации библиотеки уже зарегистрированы, продукт добавляет
 * свои в [configureConsumer] — `component<…>()`, роли шкал, `payload<…>()`. Повтор регистрации —
 * [IllegalArgumentException]; ошибки разбора и записи — `SerializationException`, наследник
 * [IllegalArgumentException].
 */
public object UiDesignJson {
    public operator fun invoke(configureConsumer: UiDesignJsonBuilder.() -> Unit = {}): Json {
        val builder = UiDesignJsonBuilder()
        builder.component<Box>()
        configureConsumer(builder)
        return builder.build()
    }
}
"""
const val COMPONENT_REGISTRATION_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import io.github.nakulov.uidesign.runtime.json.UiDesignJsonBuilder
import kotlinx.serialization.serializer

public inline fun <reified T : Component> UiDesignJsonBuilder.component() {
    implementation(
        base = Component::class,
        type = T::class,
        serializer = serializer<T>(),
    )
}
"""
const val TINT_REGISTRATION_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.foundation.color

import io.github.nakulov.uidesign.runtime.ColorValue
import io.github.nakulov.uidesign.runtime.json.CustomRole
import io.github.nakulov.uidesign.runtime.json.UiDesignJsonBuilder
import kotlinx.serialization.serializer

public fun UiDesignJsonBuilder.tints(vararg roles: Tint) {
    roles(
        type = Tint::class,
        scale = "foundation/color/Tint",
        roles = roles.toList(),
        custom = CustomRole(
            serializer = serializer<ColorValue>(),
            roleFunction = { value -> TintCustom(value = value) },
            valueFunction = { role -> role.value },
        ),
    )
}
"""

internal fun makeComponentDeclaration(): Declaration {
    return Declaration.BaseType(
        name = Name(directory = COMPONENT_ENTITY, simple = COMPONENT_TYPE),
        fields = listOf(
            Field(
                name = "id",
                type = TypeUse.Declared(name = Name(directory = COMPONENT_ENTITY, simple = "ComponentId")),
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
        name = Name(directory = "core/text", simple = "Weight"),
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
        name = Name(directory = "components/divider", simple = "Divider"),
        fields = emptyList(),
    )
}

internal fun makeDividerFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/components/divider/Divider.kt", text = DIVIDER_TEXT)
}

internal fun makeFeedDeclaration(): Declaration {
    val component = Name(directory = COMPONENT_ENTITY, simple = COMPONENT_TYPE)
    val banner = Name(directory = "components/banner", simple = "Banner")
    return Declaration.ObjectType(
        name = Name(directory = "components/feed", simple = "Feed"),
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
        name = Name(directory = "core/text", simple = "Count"),
        kind = Constructs.INTEGER,
        bounds = Bounds(min = 1.0),
    )
}

internal fun makeCountFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/text/Count.kt", text = COUNT_TEXT)
}

internal fun makePercentDeclaration(): Declaration {
    return Declaration.NamedType(
        name = Name(directory = "core/text", simple = "Percent"),
        kind = Constructs.INTEGER,
        bounds = Bounds(min = 0.0, max = 100.0),
    )
}

internal fun makePercentFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/text/Percent.kt", text = PERCENT_TEXT)
}

internal fun makeGridDeclaration(): Declaration {
    val integer = TypeUse.Primitive(kind = Constructs.INTEGER)
    return Declaration.ObjectType(
        name = Name(directory = "core/grid", simple = "Grid"),
        fields = listOf(
            Field(
                name = "offset",
                type = integer,
                isRequired = true,
                bounds = Bounds(min = -1.0),
            ),
            Field(
                name = "columns",
                type = integer,
                isRequired = true,
                bounds = Bounds(min = 2.0, max = 3.0),
            ),
            Field(
                name = "ratio",
                type = TypeUse.Primitive(kind = Constructs.FLOAT),
                isRequired = false,
                bounds = Bounds(exclusiveMin = 0.5),
            ),
        ),
    )
}

internal fun makeGridFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/grid/Grid.kt", text = GRID_TEXT)
}

internal fun makePeriodDeclaration(): Declaration {
    return Declaration.UnionType(
        name = Name(directory = "core/period", simple = "Period"),
        variants = listOf(
            makePeriodVariant(name = "day", max = 31.0),
            makePeriodVariant(name = "workHour", max = 24.0),
        ),
    )
}

internal fun makePeriodFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/period/Period.kt", text = PERIOD_TEXT)
}

internal fun makePeriodSerializerFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/period/PeriodSerializer.kt", text = PERIOD_SERIALIZER_TEXT)
}

private fun makePeriodVariant(name: String, max: Double): Variant {
    return Variant.Data(
        name = name,
        fields = listOf(
            Field(
                name = Constructs.VALUE,
                type = TypeUse.Primitive(kind = Constructs.INTEGER),
                isRequired = true,
                bounds = Bounds(max = max),
            ),
        ),
    )
}

internal fun makeSizingDeclaration(): Declaration {
    return Declaration.EnumType(
        name = Name(directory = "core/layout", simple = "LayoutSizing"),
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
        name = Name(directory = "foundation/spacing", simple = "Spacing"),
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

internal fun makeMarkDeclaration(): Declaration {
    return makeMarkUnion(directory = "core/mark")
}

internal fun makeDefinitionMarkDeclaration(): Declaration {
    return makeMarkUnion(directory = "core/mark/definitions")
}

internal fun makeDefinitionMarkFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/mark/definitions/Mark.kt", text = DEFINITION_MARK_TEXT)
}

internal fun makeDefinitionMarkSerializerFile(): TextFile {
    return TextFile(
        path = "io/github/nakulov/uidesign/core/mark/definitions/MarkSerializer.kt",
        text = DEFINITION_MARK_SERIALIZER_TEXT,
    )
}

internal fun makeMarkFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/mark/Mark.kt", text = MARK_TEXT)
}

internal fun makeMarkSerializerFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/mark/MarkSerializer.kt", text = MARK_SERIALIZER_TEXT)
}

internal fun makeGestureDeclaration(): Declaration {
    return Declaration.OpenType(
        name = makeGestureName(),
        variants = listOf(Variant.Empty(name = TAP), Variant.Empty(name = HOLD)),
        fields = listOf(makePayloadField(isOverride = false)),
    )
}

internal fun makeTileGestureDeclaration(): Declaration {
    return Declaration.UnionType(
        name = Name(directory = TILE_ENTITY, simple = TILE_GESTURE_TYPE),
        variants = listOf(Variant.Data(name = TAP, fields = listOf(makePayloadField(isOverride = true)))),
        parent = makeGestureName(),
    )
}

internal fun makeDotGestureDeclaration(): Declaration {
    return Declaration.UnionType(
        name = Name(directory = "components/dot", simple = "DotGesture"),
        variants = emptyList(),
        parent = makeGestureName(),
    )
}

internal fun makeGestureFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/gesture/Gesture.kt", text = GESTURE_TEXT)
}

internal fun makeGestureTapFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/gesture/GestureTap.kt", text = GESTURE_TAP_TEXT)
}

internal fun makeGestureHoldFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/gesture/GestureHold.kt", text = GESTURE_HOLD_TEXT)
}

internal fun makeTileGestureFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/components/tile/TileGesture.kt", text = TILE_GESTURE_TEXT)
}

internal fun makeTileGestureSerializerFile(): TextFile {
    return TextFile(
        path = "io/github/nakulov/uidesign/components/tile/TileGestureSerializer.kt",
        text = TILE_GESTURE_SERIALIZER_TEXT,
    )
}

internal fun makeDotGestureFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/components/dot/DotGesture.kt", text = DOT_GESTURE_TEXT)
}

internal fun makeDotGestureSerializerFile(): TextFile {
    return TextFile(
        path = "io/github/nakulov/uidesign/components/dot/DotGestureSerializer.kt",
        text = DOT_GESTURE_SERIALIZER_TEXT,
    )
}

internal fun makeTileInteractionDeclaration(): Declaration {
    val gesture = Name(directory = TILE_ENTITY, simple = TILE_GESTURE_TYPE)
    val value = Field(
        name = Constructs.VALUE,
        type = TypeUse.Primitive(kind = Constructs.STRING),
        isRequired = true,
    )
    return Declaration.InteractionType(
        name = Name(directory = TILE_ENTITY, simple = "TileInteraction"),
        variants = listOf(
            Variant.Data(name = TAP, fields = listOf(makeEventField(gesture, TAP), value)),
            Variant.Data(name = HOLD, fields = listOf(makeEventField(gesture, HOLD))),
        ),
    )
}

internal fun makeTileInteractionFile(): TextFile {
    return TextFile(
        path = "io/github/nakulov/uidesign/components/tile/TileInteraction.kt",
        text = TILE_INTERACTION_TEXT,
    )
}

internal fun makeSwitchInteractionDeclaration(): Declaration {
    val gesture = Name(directory = SWITCH_ENTITY, simple = "SwitchGesture")
    val value = Field(
        name = Constructs.VALUE,
        type = TypeUse.Primitive(kind = Constructs.BOOLEAN),
        isRequired = true,
    )
    return Declaration.InteractionType(
        name = Name(directory = SWITCH_ENTITY, simple = "SwitchInteraction"),
        variants = listOf(Variant.Data(name = TAP, fields = listOf(makeEventField(gesture, TAP), value))),
    )
}

internal fun makeSwitchInteractionFile(): TextFile {
    return TextFile(
        path = "io/github/nakulov/uidesign/components/switch/SwitchInteraction.kt",
        text = SWITCH_INTERACTION_TEXT,
    )
}

private fun makeEventField(gesture: Name, variant: String): Field {
    return Field(
        name = "event",
        type = TypeUse.Declared(name = gesture, variant = variant),
        isRequired = true,
        isOverride = true,
    )
}

private fun makeGestureName(): Name {
    return Name(directory = GESTURE_ENTITY, simple = GESTURE_TYPE)
}

private fun makePayloadField(isOverride: Boolean): Field {
    return Field(
        name = Constructs.PAYLOAD,
        type = TypeUse.Primitive(kind = Constructs.PAYLOAD),
        isRequired = true,
        isOverride = isOverride,
    )
}

internal fun makeTintDeclaration(): Declaration {
    return Declaration.RoleType(
        name = Name(directory = "foundation/color", simple = "Tint"),
        valueType = TypeUse.Primitive(kind = Constructs.COLOR),
        isCustom = true,
    )
}

internal fun makeTintFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/foundation/color/Tint.kt", text = TINT_TEXT)
}

internal fun makeTintCustomFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/foundation/color/TintCustom.kt", text = TINT_CUSTOM_TEXT)
}

internal fun makeShadeDeclaration(): Declaration {
    return Declaration.RoleType(
        name = Name(directory = "foundation/color", simple = "Shade"),
        valueType = TypeUse.Primitive(kind = Constructs.COLOR),
        isCustom = false,
    )
}

internal fun makeShadeFiles(): List<TextFile> {
    return listOf(
        TextFile(path = "io/github/nakulov/uidesign/foundation/color/Shade.kt", text = SHADE_TEXT),
        TextFile(
            path = "io/github/nakulov/uidesign/foundation/color/ShadeRegistration.kt",
            text = SHADE_REGISTRATION_TEXT,
        ),
        TextFile(
            path = "io/github/nakulov/uidesign/foundation/color/ShadeSerializer.kt",
            text = SHADE_SERIALIZER_TEXT,
        ),
    )
}

internal fun makeBoxDeclaration(): Declaration {
    val component = Name(directory = COMPONENT_ENTITY, simple = COMPONENT_TYPE)
    return Declaration.ObjectType(
        name = Name(directory = "components/box", simple = "Box"),
        fields = listOf(
            Field(
                name = "id",
                type = TypeUse.Declared(name = Name(directory = COMPONENT_ENTITY, simple = "ComponentId")),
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
                name = ENABLED_FIELD,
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

internal fun makeSpacingSerializerFile(): TextFile {
    return TextFile(
        path = "io/github/nakulov/uidesign/foundation/spacing/SpacingSerializer.kt",
        text = SPACING_SERIALIZER_TEXT,
    )
}

internal fun makeTintSerializerFile(): TextFile {
    return TextFile(
        path = "io/github/nakulov/uidesign/foundation/color/TintSerializer.kt",
        text = TINT_SERIALIZER_TEXT,
    )
}

internal fun makeComponentSerializerFile(): TextFile {
    return TextFile(
        path = "io/github/nakulov/uidesign/core/component/ComponentSerializer.kt",
        text = COMPONENT_SERIALIZER_TEXT,
    )
}

internal fun makeSlotDeclaration(): Declaration {
    val boolean = TypeUse.Primitive(kind = Constructs.BOOLEAN)
    val enabled = Field(
        name = ENABLED_FIELD,
        type = boolean,
        isRequired = true,
    )
    return Declaration.ObjectType(
        name = Name(directory = "core/slot", simple = "Slot"),
        fields = listOf(enabled, enabled.copy(name = "focused", defaultsTo = enabled.name)),
    )
}

internal fun makeSlotFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/slot/Slot.kt", text = SLOT_TEXT)
}

internal fun makeToggleDeclaration(): Declaration {
    val value = Field(
        name = Constructs.VALUE,
        type = TypeUse.Primitive(kind = Constructs.BOOLEAN),
        isRequired = true,
    )
    val fixed = Variant.Data(
        name = SIZE_FIXED_VARIANT,
        fields = listOf(value),
        isValue = true,
    )
    return Declaration.UnionType(name = Name(directory = "core/toggle", simple = "Toggle"), variants = listOf(fixed))
}

internal fun makeToggleFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/toggle/Toggle.kt", text = TOGGLE_TEXT)
}

internal fun makeToggleSerializerFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/toggle/ToggleSerializer.kt", text = TOGGLE_SERIALIZER_TEXT)
}

internal fun makeSizeDeclaration(): Declaration {
    return Declaration.UnionType(
        name = makeSizeTypeName(),
        variants = listOf(
            Variant.Empty(name = "hug"),
            Variant.Data(
                name = SIZE_FIXED_VARIANT,
                fields = listOf(
                    Field(
                        name = Constructs.VALUE,
                        type = TypeUse.Primitive(kind = Constructs.INTEGER),
                        isRequired = true,
                    ),
                ),
                isValue = true,
            ),
        ),
    )
}

internal fun makeFrameDeclaration(): Declaration {
    return Declaration.ObjectType(
        name = Name(directory = "core/frame", simple = "Frame"),
        fields = listOf(
            Field(
                name = "size",
                type = TypeUse.Declared(name = makeSizeTypeName(), variant = SIZE_FIXED_VARIANT),
                isRequired = true,
                isNarrowed = true,
            ),
        ),
    )
}

internal fun makeFrameFiles(): List<TextFile> {
    return listOf(
        TextFile(path = "io/github/nakulov/uidesign/core/frame/Frame.kt", text = FRAME_TEXT),
        TextFile(path = "io/github/nakulov/uidesign/core/size/Size.kt", text = SIZE_TEXT),
        TextFile(
            path = "io/github/nakulov/uidesign/core/size/SizeFixedSerializer.kt",
            text = SIZE_FIXED_SERIALIZER_TEXT,
        ),
        TextFile(path = "io/github/nakulov/uidesign/core/size/SizeSerializer.kt", text = SIZE_SERIALIZER_TEXT),
    )
}

internal fun makeNoteDeclaration(): Declaration {
    return Declaration.ObjectType(
        name = Name(directory = "components/note", simple = "Note"),
        fields = listOf(
            Field(
                name = "title",
                type = TypeUse.Primitive(kind = Constructs.STRING),
                isRequired = true,
                documentation = Documentation(
                    description = TITLE_DESCRIPTION,
                    releases = listOf(
                        Release(
                            platform = Constructs.ANDROID,
                            status = RELEASED,
                            version = RELEASE_VERSION,
                        ),
                        Release(platform = FIGMA, status = Constructs.WILL_NOT_BE_RELEASED),
                    ),
                ),
            ),
        ),
        documentation = Documentation(description = NOTE_DESCRIPTION, behavior = NOTE_BEHAVIOR),
    )
}

internal fun makeNoteFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/components/note/Note.kt", text = NOTE_TEXT)
}

internal fun makeCaptionDeclaration(): Declaration {
    return Declaration.EnumType(
        name = Name(directory = "core/caption", simple = "Caption"),
        entries = listOf(
            Variant.Empty(name = "exact", documentation = Documentation(description = EXACT_DESCRIPTION)),
            Variant.Empty(name = "exceeded", documentation = Documentation(description = EXCEEDED_DESCRIPTION)),
            Variant.Empty(name = "fullPart", documentation = Documentation(description = FULL_PART_DESCRIPTION)),
            Variant.Empty(name = "longWord", documentation = Documentation(description = LONG_WORD_DESCRIPTION)),
        ),
    )
}

internal fun makeCaptionFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/caption/Caption.kt", text = CAPTION_TEXT)
}

internal fun makeShapeDeclaration(): Declaration {
    return Declaration.UnionType(
        name = Name(directory = SHAPE_ENTITY, simple = "Shape"),
        variants = listOf(makeRoundEntry()),
    )
}

internal fun makeSideDeclaration(): Declaration {
    return Declaration.EnumType(
        name = Name(directory = SHAPE_ENTITY, simple = "Side"),
        entries = listOf(makeRoundEntry()),
    )
}

internal fun makeSignalDeclaration(): Declaration {
    return Declaration.OpenType(
        name = Name(directory = SHAPE_ENTITY, simple = "Signal"),
        variants = listOf(makeRoundEntry()),
        fields = emptyList(),
    )
}

private fun makeRoundEntry(): Variant.Empty {
    return Variant.Empty(name = ROUND_VARIANT, documentation = Documentation(description = ROUND_DESCRIPTION))
}

internal fun makeShapeFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/shape/Shape.kt", text = SHAPE_TEXT)
}

internal fun makeShapeSerializerFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/shape/ShapeSerializer.kt", text = SHAPE_SERIALIZER_TEXT)
}

internal fun makeSideFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/shape/Side.kt", text = SIDE_TEXT)
}

internal fun makeSignalFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/shape/Signal.kt", text = SIGNAL_TEXT)
}

internal fun makeSignalRoundFile(): TextFile {
    return TextFile(path = "io/github/nakulov/uidesign/core/shape/SignalRound.kt", text = SIGNAL_ROUND_TEXT)
}

internal fun makeEntryFile(): TextFile {
    return TextFile(path = ENTRY_PATH, text = ENTRY_TEXT)
}

internal fun makeBoxEntryFile(): TextFile {
    return TextFile(path = ENTRY_PATH, text = BOX_ENTRY_TEXT)
}

internal fun makeComponentRegistrationFile(): TextFile {
    return TextFile(
        path = "io/github/nakulov/uidesign/core/component/ComponentRegistration.kt",
        text = COMPONENT_REGISTRATION_TEXT,
    )
}

internal fun makeTintRegistrationFile(): TextFile {
    return TextFile(
        path = "io/github/nakulov/uidesign/foundation/color/TintRegistration.kt",
        text = TINT_REGISTRATION_TEXT,
    )
}

private fun makeSizeTypeName(): Name {
    return Name(directory = "core/size", simple = "Size")
}

private fun makeMarkUnion(directory: String): Declaration {
    return Declaration.UnionType(
        name = Name(directory = directory, simple = "Mark"),
        variants = listOf(Variant.Data(name = "blank", fields = emptyList())),
    )
}
