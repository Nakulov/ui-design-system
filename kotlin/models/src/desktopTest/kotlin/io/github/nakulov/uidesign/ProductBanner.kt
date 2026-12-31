package io.github.nakulov.uidesign

import io.github.nakulov.uidesign.core.appearance.Appearance
import io.github.nakulov.uidesign.core.component.Component
import io.github.nakulov.uidesign.core.component.definitions.ComponentId
import io.github.nakulov.uidesign.core.component.definitions.ComponentTestId
import io.github.nakulov.uidesign.core.component.definitions.indicator.ComponentIndicator
import io.github.nakulov.uidesign.core.layout.Layout
import io.github.nakulov.uidesign.core.layout.definitions.dimension.LayoutDimension
import io.github.nakulov.uidesign.core.layout.definitions.dimension.LayoutSizing
import io.github.nakulov.uidesign.core.padding.Padding
import io.github.nakulov.uidesign.foundation.spacing.Spacing
import io.github.nakulov.uidesign.runtime.json.UniqueVariantsSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Компонент продукта для спеки UiDesignJson: реализует базовую модель вне библиотеки.
@Serializable
@SerialName("ProductBanner")
data class ProductBanner(
    @SerialName("title")
    val title: String,
    @SerialName("layout")
    override val layout: Layout = Layout(
        width = LayoutDimension(sizing = LayoutSizing.Hug),
        height = LayoutDimension(sizing = LayoutSizing.Hug),
    ),
    @SerialName("padding")
    override val padding: Padding = Padding.All(value = Spacing.Zero),
    @SerialName("appearance")
    override val appearance: Appearance = Appearance.Plain(),
    @SerialName("id")
    override val id: ComponentId? = null,
    @SerialName("testId")
    override val testId: ComponentTestId? = null,
    @SerialName("indicators")
    override val indicators: List<ComponentIndicator>? = null,
    @SerialName("events")
    @Serializable(with = UniqueVariantsSerializer::class)
    override val events: Set<BannerEvent>? = null,
) : Component
