package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.linking.TypeUse
import io.github.nakulov.uidesign.generator.reading.Constructs

const val SAMPLE_TINT_PATH = "io/github/nakulov/uidesign/SampleTint.kt"
const val RENDER_CALLS_PATH = "io/github/nakulov/uidesign/core/component/ComponentRenderCalls.kt"
const val RENDERERS_BRIDGE_PATH = "io/github/nakulov/uidesign/core/component/ComponentRenderersBridge.kt"
const val RENDERERS_SPEC_PATH = "io/github/nakulov/uidesign/core/component/ComponentRenderersSpec.kt"
const val COMPONENT_CONTRACT_PATH = "core/component/Component.json"
const val LAYOUT_CONTRACT_PATH = "core/layout/Layout.json"
const val LAYOUT_SAMPLE_PATH = "core/layout/samples/min.json"
const val RENDERED_DIVIDER_ENTITY = "components/divider"
const val RENDERED_DIVIDER_TYPE = "Divider"
const val RENDER_CALLS_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.ui.Modifier
import io.github.nakulov.uidesign.runtime.Interaction

public interface ComponentRenderCalls {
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

public class ComponentRenderersBridge(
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
import io.github.nakulov.kotestkit.then
import io.github.nakulov.uidesign.SampleTint
import io.github.nakulov.uidesign.UiDesignJson
import io.github.nakulov.uidesign.composeOnce
import io.github.nakulov.uidesign.foundation.colorrole.tints
import io.github.nakulov.uidesign.readSample
import io.github.nakulov.uidesign.runtime.Interaction
import io.github.nakulov.uidesign.runtime.JsonPayload
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.mockk.mockk
import io.mockk.verifySequence

public class ComponentRenderersSpec : BehaviorSpec({
    isolationMode = IsolationMode.InstancePerRoot

    val json = UiDesignJson {
        tints(
            SampleTint(name = "warm"),
            SampleTint(name = "cold"),
        )
        payload<JsonPayload>()
    }
    val modifier: Modifier = object : Modifier.Element {}
    val interactionConsumer = mockk<(Interaction) -> Unit>()
    val calls = mockk<ComponentRenderCalls>(relaxUnitFun = true)
    val renderers = ComponentRenderersBridge(calls)

    given(name = "components/box/samples/max.json") {
        val component = json.readSample<Component>(resource = "components/box/samples/max.json")
        `when` {
            composeOnce { renderers.Render(component, modifier, interactionConsumer) }
            then {
                verifySequence { calls.box(component, modifier, interactionConsumer) }
            }
        }
    }

    given(name = "components/card/samples/min.json") {
        val component = json.readSample<Component>(resource = "components/card/samples/min.json")
        `when` {
            composeOnce { renderers.Render(component, modifier, interactionConsumer) }
            then {
                verifySequence { calls.card(component, modifier, interactionConsumer) }
            }
        }
    }

    given(name = "components/card/samples/wide.json") {
        val component = json.readSample<Component>(resource = "components/card/samples/wide.json")
        `when` {
            composeOnce { renderers.Render(component, modifier, interactionConsumer) }
            then {
                verifySequence { calls.card(component, modifier, interactionConsumer) }
            }
        }
    }

    given(name = "компонент продукта → Other") {
        val sample = json.readSample<Component>(resource = "components/box/samples/max.json")
        val component = object : Component by sample {}
        `when` {
            composeOnce { renderers.Render(component, modifier, interactionConsumer) }
            then {
                verifySequence { calls.other(component, modifier, interactionConsumer) }
            }
        }
    }
})
"""
const val OTHER_RENDER_CALLS_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.ui.Modifier
import io.github.nakulov.uidesign.runtime.Interaction

public interface ComponentRenderCalls {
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

public class ComponentRenderersBridge(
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
import io.github.nakulov.uidesign.UiDesignJson
import io.github.nakulov.uidesign.runtime.Interaction
import io.github.nakulov.uidesign.runtime.JsonPayload
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.mockk.mockk

public class ComponentRenderersSpec : BehaviorSpec({
    isolationMode = IsolationMode.InstancePerRoot

    val json = UiDesignJson {
        payload<JsonPayload>()
    }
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
            name = Name(entity = "foundation/colorRole", simple = TINT_ROLE),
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
        "foundation/colorRole/Tint.json",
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
        TextFile(path = SAMPLE_TINT_PATH, text = SAMPLE_TINT_TEXT),
        TextFile(path = RENDER_CALLS_PATH, text = RENDER_CALLS_TEXT),
        TextFile(path = RENDERERS_BRIDGE_PATH, text = RENDERERS_BRIDGE_TEXT),
        TextFile(path = RENDERERS_SPEC_PATH, text = RENDERERS_SPEC_TEXT),
    )
}

internal fun makeOtherSpecFiles(): List<TextFile> {
    return listOf(
        TextFile(path = RENDER_CALLS_PATH, text = OTHER_RENDER_CALLS_TEXT),
        TextFile(path = RENDERERS_BRIDGE_PATH, text = OTHER_RENDERERS_BRIDGE_TEXT),
        TextFile(path = RENDERERS_SPEC_PATH, text = OTHER_RENDERERS_SPEC_TEXT),
    )
}
