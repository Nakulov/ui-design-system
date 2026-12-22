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

const val OPAQUE_ARGB = 0xFF112233L
const val TRANSLUCENT_ARGB = 0x80112233L
const val OPAQUE_HEX = "#112233"
const val TRANSLUCENT_HEX = "#11223380"
const val TRANSPARENT_HEX = "#00000000"
const val LOWERCASE_HEX = "#abcdef"
const val SHORT_HEX = "#12345"
const val LOWERCASE_MESSAGE = "цвет «#abcdef»: ожидается #RRGGBB или #RRGGBBAA в верхнем регистре"
const val SHORT_MESSAGE = "цвет «#12345»: ожидается #RRGGBB или #RRGGBBAA в верхнем регистре"

fun makeOpaqueColor(): ColorValue {
    return ColorValue(argb = OPAQUE_ARGB)
}

fun makeTranslucentColor(): ColorValue {
    return ColorValue(argb = TRANSLUCENT_ARGB)
}
