package io.github.nakulov.uidesign.components.textfield.definitions.lines

import io.github.nakulov.uidesign.components.text.definitions.maxlines.MaxLines

const val LINES_MIN = 3

fun makeUnlimitedLines(): TextFieldLines {
    return TextFieldLines.Multi(min = LINES_MIN, max = MaxLines.Unlimited)
}
