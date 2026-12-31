package io.github.nakulov.uidesign.components.pressable.definitions

import io.github.nakulov.uidesign.core.appearance.Appearance
import io.github.nakulov.uidesign.core.component.Component
import io.github.nakulov.uidesign.core.component.definitions.ComponentId
import io.github.nakulov.uidesign.core.component.definitions.ComponentTestId
import io.github.nakulov.uidesign.core.component.definitions.indicator.ComponentIndicator
import io.github.nakulov.uidesign.core.event.Event
import io.github.nakulov.uidesign.core.layout.Layout
import io.github.nakulov.uidesign.core.layout.definitions.dimension.LayoutDimension
import io.github.nakulov.uidesign.core.layout.definitions.dimension.LayoutSizing
import io.github.nakulov.uidesign.core.padding.Padding
import io.github.nakulov.uidesign.foundation.spacing.Spacing

const val MIXED_MESSAGE = "pressed: другая реализация, чем default"

fun makeLeaf(): Component {
    return object : Component {
        override val id: ComponentId? = null
        override val testId: ComponentTestId? = null
        override val layout: Layout = makeHugLayout()
        override val padding: Padding = Padding.All(value = Spacing.Zero)
        override val appearance: Appearance = Appearance.Plain()
        override val indicators: List<ComponentIndicator>? = null
        override val events: Set<Event>? = null
    }
}

fun makeOtherLeaf(): Component {
    return object : Component {
        override val id: ComponentId? = null
        override val testId: ComponentTestId? = null
        override val layout: Layout = makeHugLayout()
        override val padding: Padding = Padding.All(value = Spacing.Zero)
        override val appearance: Appearance = Appearance.Plain()
        override val indicators: List<ComponentIndicator>? = null
        override val events: Set<Event>? = null
    }
}

fun makeStates(leaf: Component): PressableStates<Component> {
    return PressableStates(
        default = leaf,
        pressed = leaf,
        disabled = leaf,
    )
}

private fun makeHugLayout(): Layout {
    return Layout(
        width = LayoutDimension(sizing = LayoutSizing.Hug),
        height = LayoutDimension(sizing = LayoutSizing.Hug),
    )
}
