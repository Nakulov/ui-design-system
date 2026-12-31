package io.github.nakulov.uidesign.components.pressable

import io.github.nakulov.uidesign.components.pressable.definitions.PressableStates
import io.github.nakulov.uidesign.core.appearance.Appearance
import io.github.nakulov.uidesign.core.component.Component
import io.github.nakulov.uidesign.core.component.definitions.ComponentId
import io.github.nakulov.uidesign.core.component.definitions.ComponentIndicator
import io.github.nakulov.uidesign.core.component.definitions.ComponentTestId
import io.github.nakulov.uidesign.core.event.Event
import io.github.nakulov.uidesign.core.layout.Layout
import io.github.nakulov.uidesign.core.layout.definitions.LayoutDimension
import io.github.nakulov.uidesign.core.layout.definitions.LayoutSizing
import io.github.nakulov.uidesign.core.padding.Padding
import io.github.nakulov.uidesign.foundation.spacing.Spacing

const val MIXED_MESSAGE = "pressed: другая реализация, чем default"

fun makeHugLayout(): Layout {
    return Layout(
        width = LayoutDimension(sizing = LayoutSizing.Hug),
        height = LayoutDimension(sizing = LayoutSizing.Hug),
    )
}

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

fun makeControl(): Appearance.Control {
    return Appearance.Control(
        default = Appearance.Plain(),
        pressed = Appearance.Plain(),
        disabled = Appearance.Plain(),
    )
}

fun makeStates(leaf: Component): PressableStates<Component> {
    return PressableStates(
        default = leaf,
        pressed = leaf,
        disabled = leaf,
    )
}

fun makePressable(leaf: Component): Pressable {
    return Pressable(
        id = null,
        layout = makeHugLayout(),
        padding = Padding.All(value = Spacing.Zero),
        appearance = makeControl(),
        indicators = null,
        events = null,
        enabled = true,
        states = makeStates(leaf),
    )
}
