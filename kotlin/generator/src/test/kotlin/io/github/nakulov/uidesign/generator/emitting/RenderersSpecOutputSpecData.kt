package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.linking.TypeUse
import io.github.nakulov.uidesign.generator.reading.Constructs

const val SAMPLE_TINT_PATH = "io/github/nakulov/uidesign/SampleTint.kt"
const val SAMPLE_JSON_PATH = "io/github/nakulov/uidesign/SampleJson.kt"
const val RENDER_CALLS_PATH = "io/github/nakulov/uidesign/core/component/ComponentRenderCalls.kt"
const val RENDERERS_BRIDGE_PATH = "io/github/nakulov/uidesign/core/component/ComponentRenderersBridge.kt"
const val RENDERERS_SPEC_PATH = "io/github/nakulov/uidesign/core/component/ComponentRenderersSpec.kt"
const val COMPONENT_CONTRACT_PATH = "core/component/Component.json"
const val LAYOUT_CONTRACT_PATH = "core/layout/Layout.json"
const val LAYOUT_SAMPLE_PATH = "core/layout/samples/min.json"
const val RENDERED_DIVIDER_ENTITY = "components/divider"
const val RENDERED_DIVIDER_TYPE = "Divider"
const val SAMPLE_JSON_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign

import io.github.nakulov.uidesign.foundation.color.tints
import io.github.nakulov.uidesign.runtime.JsonPayload
import kotlinx.serialization.json.Json

internal object SampleJson {
    public val json: Json = UiDesignJson {
                tints(
                    SampleTint(name = "warm"),
                    SampleTint(name = "cold"),
                )
                payload<JsonPayload>()
            }
}
"""
const val OTHER_SAMPLE_JSON_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign

import io.github.nakulov.uidesign.runtime.JsonPayload
import kotlinx.serialization.json.Json

internal object SampleJson {
    public val json: Json = UiDesignJson {
                payload<JsonPayload>()
            }
}
"""
const val RENDER_CALLS_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.ui.Modifier
import io.github.nakulov.uidesign.runtime.Interaction

internal interface ComponentRenderCalls {
    public fun box(
        component: Component,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    )

    public fun card(
        component: Component,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    )

    public fun divider(
        component: Component,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    )

    public fun other(
        component: Component,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    )
}
"""
const val RENDERERS_BRIDGE_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.nakulov.uidesign.components.box.Box
import io.github.nakulov.uidesign.components.card.Card
import io.github.nakulov.uidesign.components.divider.Divider
import io.github.nakulov.uidesign.runtime.Interaction

internal class ComponentRenderersBridge(
    private val calls: ComponentRenderCalls,
) : ComponentRenderers {
    @Composable
    override fun Box(
        component: Box,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    ) {
        calls.box(
            component,
            modifier,
            interactionConsumer,
        )
    }

    @Composable
    override fun Card(
        component: Card,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    ) {
        calls.card(
            component,
            modifier,
            interactionConsumer,
        )
    }

    @Composable
    override fun Divider(
        component: Divider,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    ) {
        calls.divider(
            component,
            modifier,
            interactionConsumer,
        )
    }

    @Composable
    override fun Other(
        component: Component,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    ) {
        calls.other(
            component,
            modifier,
            interactionConsumer,
        )
    }
}
"""
const val RENDERERS_SPEC_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.ui.Modifier
import io.github.nakulov.kotestkit.`when`
import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.then
import io.github.nakulov.kotestkit.withGivens
import io.github.nakulov.uidesign.SampleJson
import io.github.nakulov.uidesign.composeOnce
import io.github.nakulov.uidesign.readSample
import io.github.nakulov.uidesign.runtime.Interaction
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.mockk.mockk
import io.mockk.verifySequence

public class ComponentRenderersSpec : BehaviorSpec({
    isolationMode = IsolationMode.InstancePerRoot

    val json = SampleJson.json
    val modifier: Modifier = object : Modifier.Element {}
    val interactionConsumer = mockk<(Interaction) -> Unit>()
    val calls = mockk<ComponentRenderCalls>(relaxUnitFun = true)
    val renderers = ComponentRenderersBridge(calls)
    val boxConsumer = { component: Component ->
        calls.box(
            component,
            modifier,
            interactionConsumer,
        )
    }
    val cardConsumer = { component: Component ->
        calls.card(
            component,
            modifier,
            interactionConsumer,
        )
    }

    withGivens(
        nameFn = { case -> "Render: ${'$'}{case.arg1}" },
        case(arg1 = "components/box/samples/max.json", arg2 = boxConsumer),
        case(arg1 = "components/card/samples/min.json", arg2 = cardConsumer),
        case(arg1 = "components/card/samples/wide.json", arg2 = cardConsumer),
    ) { resource, callConsumer ->
        val component = json.readSample<Component>(resource)
        `when` {
            composeOnce {
                renderers.Render(
                    component,
                    modifier,
                    interactionConsumer,
                )
            }
            then {
                verifySequence {
                    callConsumer(component)
                }
            }
        }
    }

    given(name = "компонент продукта → Other") {
        val sample = json.readSample<Component>(resource = "components/box/samples/max.json")
        val component = object : Component by sample {}
        `when` {
            composeOnce {
                renderers.Render(
                    component,
                    modifier,
                    interactionConsumer,
                )
            }
            then {
                verifySequence {
                    calls.other(
                        component,
                        modifier,
                        interactionConsumer,
                    )
                }
            }
        }
    }
})
"""
const val OTHER_RENDER_CALLS_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.ui.Modifier
import io.github.nakulov.uidesign.runtime.Interaction

internal interface ComponentRenderCalls {
    public fun other(
        component: Component,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    )
}
"""
const val OTHER_RENDERERS_BRIDGE_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.nakulov.uidesign.runtime.Interaction

internal class ComponentRenderersBridge(
    private val calls: ComponentRenderCalls,
) : ComponentRenderers {
    @Composable
    override fun Other(
        component: Component,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    ) {
        calls.other(
            component,
            modifier,
            interactionConsumer,
        )
    }
}
"""
const val OTHER_RENDERERS_SPEC_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.ui.Modifier
import io.github.nakulov.uidesign.SampleJson
import io.github.nakulov.uidesign.runtime.Interaction
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.mockk.mockk

public class ComponentRenderersSpec : BehaviorSpec({
    isolationMode = IsolationMode.InstancePerRoot

    val json = SampleJson.json
    val modifier: Modifier = object : Modifier.Element {}
    val interactionConsumer = mockk<(Interaction) -> Unit>()
    val calls = mockk<ComponentRenderCalls>(relaxUnitFun = true)
    val renderers = ComponentRenderersBridge(calls)
})
"""

// Роль, базовая модель, реализации Card и Box, объект Layout без extends — как в RenderersOutputSpecData; реализация
// Divider — без образцов.
internal fun makeSpecDeclarations(): List<Declaration> {
    return listOf(
        Declaration.RoleType(
            name = Name(directory = "foundation/color", simple = TINT_ROLE),
            valueType = TypeUse.Primitive(kind = Constructs.COLOR),
            isCustom = false,
        ),
        makeRenderedBase(),
        makeRenderedImplementation(entity = RENDERED_CARD_ENTITY, simple = RENDERED_CARD_TYPE),
        makeRenderedImplementation(entity = RENDERED_BOX_ENTITY, simple = RENDERED_BOX_TYPE),
        makeRenderedImplementation(entity = RENDERED_DIVIDER_ENTITY, simple = RENDERED_DIVIDER_TYPE),
        makeRenderedLayout(),
    )
}

internal fun makeSpecContractPaths(): List<String> {
    return listOf(
        "components/box/Box.json",
        "components/box/samples/max.json",
        "components/card/Card.json",
        "components/card/samples/min.json",
        "components/card/samples/wide.json",
        "components/divider/Divider.json",
        COMPONENT_CONTRACT_PATH,
        LAYOUT_CONTRACT_PATH,
        LAYOUT_SAMPLE_PATH,
        "foundation/color/Tint.json",
    )
}

internal fun makeLayoutContractPaths(): List<String> {
    return listOf(LAYOUT_CONTRACT_PATH, LAYOUT_SAMPLE_PATH)
}

internal fun makeBaseContractPaths(): List<String> {
    return listOf(COMPONENT_CONTRACT_PATH)
}

internal fun makeRenderSpecFiles(): List<TextFile> {
    return listOf(
        TextFile(path = SAMPLE_JSON_PATH, text = SAMPLE_JSON_TEXT),
        TextFile(path = SAMPLE_TINT_PATH, text = SAMPLE_TINT_TEXT),
        TextFile(path = RENDER_CALLS_PATH, text = RENDER_CALLS_TEXT),
        TextFile(path = RENDERERS_BRIDGE_PATH, text = RENDERERS_BRIDGE_TEXT),
        TextFile(path = RENDERERS_SPEC_PATH, text = RENDERERS_SPEC_TEXT),
    )
}

internal fun makeOtherSpecFiles(): List<TextFile> {
    return listOf(
        TextFile(path = SAMPLE_JSON_PATH, text = OTHER_SAMPLE_JSON_TEXT),
        TextFile(path = RENDER_CALLS_PATH, text = OTHER_RENDER_CALLS_TEXT),
        TextFile(path = RENDERERS_BRIDGE_PATH, text = OTHER_RENDERERS_BRIDGE_TEXT),
        TextFile(path = RENDERERS_SPEC_PATH, text = OTHER_RENDERERS_SPEC_TEXT),
    )
}
