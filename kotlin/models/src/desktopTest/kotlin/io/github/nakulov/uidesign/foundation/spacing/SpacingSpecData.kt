package io.github.nakulov.uidesign.foundation.spacing

const val SPACING_M = 12
const val SPACING_CUSTOM = 6

fun makeCustomSpacing(): Spacing {
    return Spacing.Custom(value = SPACING_CUSTOM)
}
