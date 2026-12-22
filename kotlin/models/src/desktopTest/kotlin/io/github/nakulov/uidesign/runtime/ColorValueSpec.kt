package io.github.nakulov.uidesign.runtime

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class ColorValueSpec :
    BehaviorSpec({
        withGivens(
            nameFn = { case -> "argb в пределах 32 бит: ${case.arg1}" },
            case(arg1 = OPAQUE_BLACK, arg2 = makeOpaqueBlack()),
            case(arg1 = ARGB_MIN, arg2 = makeLowestColor()),
            case(arg1 = ARGB_MAX, arg2 = makeHighestColor()),
        ) { argb, expected ->
            shouldReturnTest(expected) {
                ColorValue(argb)
            }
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
