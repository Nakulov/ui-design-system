package io.github.nakulov.uidesign

import io.github.nakulov.uidesign.core.appearance.Appearance
import io.github.nakulov.uidesign.core.component.Component
import io.github.nakulov.uidesign.core.component.ComponentId
import io.github.nakulov.uidesign.core.component.ComponentIndicator
import io.github.nakulov.uidesign.core.event.Event
import io.github.nakulov.uidesign.core.layout.Layout
import io.github.nakulov.uidesign.core.layout.LayoutDimension
import io.github.nakulov.uidesign.core.layout.LayoutSizing
import io.github.nakulov.uidesign.core.padding.Padding
import io.github.nakulov.uidesign.foundation.spacing.Spacing
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Компонент продукта для спеки UiDesignJson: реализует базовую модель вне библиотеки.
@Serializable
@SerialName("ProductBanner")
data class ProductBanner(
    @SerialName("title")
    val title: String,
    @SerialName("id")
    override val id: ComponentId? = null,
    @SerialName("layout")
    override val layout: Layout = Layout(
        width = LayoutDimension(sizing = LayoutSizing.Hug),
        height = LayoutDimension(sizing = LayoutSizing.Hug),
    ),
    @SerialName("padding")
    override val padding: Padding = Padding.All(value = Spacing.Zero),
    @SerialName("appearance")
    override val appearance: Appearance = Appearance.Plain(),
    @SerialName("indicators")
    override val indicators: List<ComponentIndicator>? = null,
    @SerialName("events")
    override val events: Set<Event>? = null,
) : Component
