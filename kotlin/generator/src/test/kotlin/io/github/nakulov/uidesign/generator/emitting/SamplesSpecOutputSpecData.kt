package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.COMPONENT_ENTITY
import io.github.nakulov.uidesign.generator.linking.COMPONENT_TYPE
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.linking.TypeUse
import io.github.nakulov.uidesign.generator.linking.Variant
import io.github.nakulov.uidesign.generator.reading.Constructs

const val TINT_ROLE = "Tint"
const val EVENT_ENTITY = "core/event"
const val SAMPLE_TINT_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign

import io.github.nakulov.uidesign.foundation.color.Tint
import io.github.nakulov.uidesign.runtime.ColorValue

internal data class SampleTint(
    override val name: String,
) : Tint {
    override val `value`: ColorValue
        get() = throw UnsupportedOperationException(/* message = */ "образцы проверяют только имена ролей")
}
"""
const val SAMPLES_SPEC_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign

import io.github.nakulov.kotestkit.serialization.withJson
import io.github.nakulov.uidesign.core.component.Component
import io.github.nakulov.uidesign.core.event.Event
import io.github.nakulov.uidesign.core.layout.Layout
import io.github.nakulov.uidesign.foundation.color.tints
import io.github.nakulov.uidesign.runtime.JsonPayload
import io.kotest.core.spec.style.BehaviorSpec

public class SamplesSpec : BehaviorSpec({
    withJson(
        json = UiDesignJson {
            tints(
                SampleTint(name = "warm"),
                SampleTint(name = "cold"),
            )
            payload<JsonPayload>()
        },
    ) {
        shouldRoundTripTest<Component>(resource = "components/box/samples/max.json")
        shouldRoundTripTest<Event>(resource = "core/event/samples/click.json")
        shouldRoundTripTest<Layout>(resource = "core/layout/samples/min.json")
    }
})
"""

// Три вида корня разбора: реализация базовой модели (Box → Component), oneOf (Event), объект без extends (Layout);
// описание `Helper` в той же сущности `core/event` — не корень: его имя не совпадает с именем сущности;
// образец открытого `oneOf` `Gesture` не проверяется: классов вариантов у него нет.
internal fun makeSampleDeclarations(): List<Declaration> {
    return listOf(
        Declaration.RoleType(
            name = Name(directory = "foundation/color", simple = TINT_ROLE),
            valueType = TypeUse.Primitive(kind = Constructs.COLOR),
            isCustom = false,
        ),
        Declaration.ObjectType(
            name = Name(directory = "components/box", simple = "Box"),
            fields = emptyList(),
            parent = Name(directory = COMPONENT_ENTITY, simple = COMPONENT_TYPE),
        ),
        Declaration.ObjectType(
            name = Name(directory = EVENT_ENTITY, simple = "Helper"),
            fields = emptyList(),
        ),
        Declaration.UnionType(
            name = Name(directory = EVENT_ENTITY, simple = "Event"),
            variants = listOf(Variant.Empty(name = "click")),
        ),
        Declaration.OpenType(
            name = Name(directory = GESTURE_ENTITY, simple = GESTURE_TYPE),
            variants = listOf(Variant.Empty(name = TAP)),
            fields = emptyList(),
        ),
        Declaration.ObjectType(
            name = Name(directory = "core/layout", simple = "Layout"),
            fields = emptyList(),
        ),
    )
}

internal fun makeSampleRoleNames(): Map<String, List<String>> {
    return mapOf(TINT_ROLE to listOf("warm", "cold"))
}

internal fun makeSampleContractPaths(): List<String> {
    return listOf(
        "components/box/Box.json",
        "components/box/samples/max.json",
        "core/event/Event.json",
        "core/event/definitions/Helper.json",
        "core/event/samples/click.json",
        "core/gesture/Gesture.json",
        "core/gesture/samples/tap.json",
        "core/layout/Layout.json",
        "core/layout/samples/min.json",
        "foundation/color/Tint.json",
    )
}

internal fun makeSampleFiles(): List<TextFile> {
    return listOf(
        TextFile(path = "io/github/nakulov/uidesign/SampleTint.kt", text = SAMPLE_TINT_TEXT),
        TextFile(path = "io/github/nakulov/uidesign/SamplesSpec.kt", text = SAMPLES_SPEC_TEXT),
    )
}
