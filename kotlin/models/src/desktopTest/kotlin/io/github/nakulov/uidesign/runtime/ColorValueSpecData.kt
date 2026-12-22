package io.github.nakulov.uidesign.runtime

const val OPAQUE_BLACK = 0xFF000000L
const val ARGB_ABOVE = 0x1FFFFFFFFL
const val ARGB_NEGATIVE = -1L
const val ARGB_MESSAGE = "argb: вне 0x00000000..0xFFFFFFFF"

fun makeOpaqueBlack(): ColorValue {
    return ColorValue(argb = OPAQUE_BLACK)
}
