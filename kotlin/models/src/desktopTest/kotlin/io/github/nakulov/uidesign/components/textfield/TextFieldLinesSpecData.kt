package io.github.nakulov.uidesign.components.textfield

import io.github.nakulov.uidesign.components.text.MaxLines

const val LINES_MIN = 3

fun makeUnlimitedLines(): TextFieldLines {
    return TextFieldLines.Multi(min = LINES_MIN, max = MaxLines.Unlimited)
}
