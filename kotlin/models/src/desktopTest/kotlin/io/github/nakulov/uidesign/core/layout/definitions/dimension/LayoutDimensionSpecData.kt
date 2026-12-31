package io.github.nakulov.uidesign.core.layout.definitions.dimension

import io.github.nakulov.uidesign.foundation.size.Size

const val LAYOUT_SMALL = 5
const val LAYOUT_LARGE = 10

fun makeBoundedDimension(): LayoutDimension {
    return LayoutDimension(
        sizing = LayoutSizing.Fill,
        min = Size.Custom(value = LAYOUT_SMALL),
        max = Size.Custom(value = LAYOUT_LARGE),
    )
}
