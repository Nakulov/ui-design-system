package io.github.nakulov.uidesign.components.textfield

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.uidesign.components.text.MaxLines
import io.kotest.core.spec.style.BehaviorSpec

class TextFieldLinesSpec :
    BehaviorSpec({
        shouldReturnTest(
            makeUnlimitedLines(),
            options = TestOptions(name = "max по умолчанию — unlimited, сравнение без числа проходит"),
        ) {
            TextFieldLines.Multi(min = LINES_MIN)
        }

        shouldThrowWithMessageTest<IllegalArgumentException>(
            message = "max: меньше min",
            options = TestOptions(name = "max-число меньше min"),
        ) {
            TextFieldLines.Multi(min = LINES_MIN, max = MaxLines.Count(value = 2))
        }

        shouldThrowWithMessageTest<IllegalArgumentException>(
            message = "value: меньше 1",
            options = TestOptions(name = "число строк меньше 1"),
        ) {
            MaxLines.Count(value = 0)
        }
    })
