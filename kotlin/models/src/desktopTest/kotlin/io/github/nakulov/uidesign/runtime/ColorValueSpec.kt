package io.github.nakulov.uidesign.runtime

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class ColorValueSpec :
    BehaviorSpec({
        shouldReturnTest(makeOpaqueBlack(), options = TestOptions(name = "argb в пределах 32 бит")) {
            ColorValue(OPAQUE_BLACK)
        }

        withGivens(
            nameFn = { case -> "argb вне 32 бит: ${case.arg1}" },
            case(arg1 = ARGB_ABOVE),
            case(arg1 = ARGB_NEGATIVE),
        ) { argb ->
            shouldThrowWithMessageTest<IllegalArgumentException>(message = ARGB_MESSAGE) {
                ColorValue(argb)
            }
        }
    })
