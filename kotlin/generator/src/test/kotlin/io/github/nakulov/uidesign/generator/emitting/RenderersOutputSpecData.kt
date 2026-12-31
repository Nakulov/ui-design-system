package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.COMPONENT_ENTITY
import io.github.nakulov.uidesign.generator.linking.COMPONENT_TYPE
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name

const val RENDERERS_PATH = "io/github/nakulov/uidesign/core/component/ComponentRenderers.kt"
const val RENDERED_BOX_ENTITY = "components/box"
const val RENDERED_BOX_TYPE = "Box"
const val RENDERED_CARD_ENTITY = "components/card"
const val RENDERED_CARD_TYPE = "Card"
const val RENDERED_LAYOUT_ENTITY = "core/layout"
const val RENDERED_LAYOUT_TYPE = "Layout"
const val COMPONENT_RENDERERS_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.nakulov.uidesign.components.box.Box
import io.github.nakulov.uidesign.components.card.Card
import io.github.nakulov.uidesign.runtime.Interaction

public interface ComponentRenderers {
    @Composable
    public fun Box(
        component: Box,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    )

    @Composable
    public fun Card(
        component: Card,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    )

    @Composable
    public fun Other(
        component: Component,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    )
}

@Composable
public fun ComponentRenderers.Render(
    component: Component,
    modifier: Modifier,
    interactionConsumer: (Interaction) -> Unit,
) {
    when (component) {
        is Box -> Box(
            component,
            modifier,
            interactionConsumer,
        )
        is Card -> Card(
            component,
            modifier,
            interactionConsumer,
        )
        else -> Other(
            component,
            modifier,
            interactionConsumer,
        )
    }
}
"""
const val OTHER_RENDERERS_TEXT = """// Сгенерировано из contracts/: не править.
package io.github.nakulov.uidesign.core.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.nakulov.uidesign.runtime.Interaction

public interface ComponentRenderers {
    @Composable
    public fun Other(
        component: Component,
        modifier: Modifier,
        interactionConsumer: (Interaction) -> Unit,
    )
}

@Composable
public fun ComponentRenderers.Render(
    component: Component,
    modifier: Modifier,
    interactionConsumer: (Interaction) -> Unit,
) {
    when (component) {
        else -> Other(
            component,
            modifier,
            interactionConsumer,
        )
    }
}
"""

// Card описан раньше Box: функции и ветки идут по имени, а не по порядку контрактов; Layout — объект без extends.
internal fun makeRenderedDeclarations(): List<Declaration> {
    return listOf(
        makeRenderedBase(),
        makeRenderedImplementation(entity = RENDERED_CARD_ENTITY, simple = RENDERED_CARD_TYPE),
        makeRenderedImplementation(entity = RENDERED_BOX_ENTITY, simple = RENDERED_BOX_TYPE),
        makeRenderedLayout(),
    )
}

internal fun makeRenderedBase(): Declaration.BaseType {
    return Declaration.BaseType(
        name = Name(directory = COMPONENT_ENTITY, simple = COMPONENT_TYPE),
        fields = emptyList(),
    )
}

internal fun makeLayoutDeclarations(): List<Declaration> {
    return listOf(makeRenderedLayout())
}

internal fun makeComponentRenderersFiles(): List<TextFile> {
    return listOf(TextFile(path = RENDERERS_PATH, text = COMPONENT_RENDERERS_TEXT))
}

internal fun makeOtherRenderersFiles(): List<TextFile> {
    return listOf(TextFile(path = RENDERERS_PATH, text = OTHER_RENDERERS_TEXT))
}

internal fun makeRenderedImplementation(entity: String, simple: String): Declaration {
    return Declaration.ObjectType(
        name = Name(directory = entity, simple = simple),
        fields = emptyList(),
        parent = Name(directory = COMPONENT_ENTITY, simple = COMPONENT_TYPE),
    )
}

internal fun makeRenderedLayout(): Declaration {
    return Declaration.ObjectType(
        name = Name(directory = RENDERED_LAYOUT_ENTITY, simple = RENDERED_LAYOUT_TYPE),
        fields = emptyList(),
    )
}
