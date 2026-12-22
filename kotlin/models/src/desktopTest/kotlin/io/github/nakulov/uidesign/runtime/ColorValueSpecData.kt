package io.github.nakulov.uidesign.runtime

const val OPAQUE_BLACK = 0xFF000000L
const val ARGB_MIN = 0L
const val ARGB_MAX = 0xFFFFFFFFL
const val ARGB_ABOVE = 0x100000000L
const val ARGB_NEGATIVE = -1L
const val ARGB_MESSAGE = "argb: вне 0x00000000..0xFFFFFFFF"

fun makeOpaqueBlack(): ColorValue {
    return ColorValue(argb = OPAQUE_BLACK)
}

fun makeLowestColor(): ColorValue {
    return ColorValue(argb = ARGB_MIN)
}

fun makeHighestColor(): ColorValue {
    return ColorValue(argb = ARGB_MAX)
}
