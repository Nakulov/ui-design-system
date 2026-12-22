package io.github.nakulov.uidesign.foundation.colorrole

import io.github.nakulov.uidesign.runtime.ColorValue

const val CUSTOM_ROLE = "custom"

fun makeThemedColor(): ThemedColor {
    return ThemedColor(light = ColorValue(argb = 0xFF000000L), dark = ColorValue(argb = 0xFFFFFFFFL))
}
