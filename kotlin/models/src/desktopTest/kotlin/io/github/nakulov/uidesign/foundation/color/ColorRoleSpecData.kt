package io.github.nakulov.uidesign.foundation.color

import io.github.nakulov.uidesign.foundation.color.definitions.ThemedColor
import io.github.nakulov.uidesign.runtime.ColorValue

const val CUSTOM_ROLE = "custom"

fun makeThemedColor(): ThemedColor {
    return ThemedColor(light = ColorValue(argb = 0xFF000000L), dark = ColorValue(argb = 0xFFFFFFFFL))
}
