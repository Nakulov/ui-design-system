package io.github.nakulov.uidesign.foundation.spacing

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class SpacingSpec :
    BehaviorSpec({
        withGivens(
            nameFn = { case -> "величина: ${case.arg1}" },
            case(
                arg1 = "значение шкалы",
                arg2 = Spacing.M,
                arg3 = SPACING_M,
            ),
            case(
                arg1 = "custom",
                arg2 = makeCustomSpacing(),
                arg3 = SPACING_CUSTOM,
            ),
        ) { _, spacing, expected ->
            shouldReturnTest(expected) {
                spacing.value
            }
        }

        shouldThrowWithMessageTest<IllegalArgumentException>(
            message = "value: меньше 0",
            options = TestOptions(name = "custom меньше 0"),
        ) {
            Spacing.Custom(value = -1)
        }
    })
