package io.github.nakulov.uidesign.runtime

const val SERIALIZED_ARGB = 0x80112233L
const val SERIALIZED_COLOR_JSON = "\"#11223380\""
const val LOWERCASE_COLOR_JSON = "\"#abcdef\""

fun makeSerializedColor(): ColorValue {
    return ColorValue(argb = SERIALIZED_ARGB)
}
