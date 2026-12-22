package io.github.nakulov.uidesign.runtime

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class ColorValueSpec : BehaviorSpec({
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

    withGivens(
        nameFn = { case -> "запись цвета: ${case.arg1}" },
        case(arg1 = OPAQUE_HEX, arg2 = makeOpaqueColor()),
        case(arg1 = TRANSLUCENT_HEX, arg2 = makeTranslucentColor()),
    ) { hex, expected ->
        shouldReturnTest(expected) {
            ColorValue(hex)
        }
    }

    withGivens(
        nameFn = { case -> "запись не по формату: ${case.arg1}" },
        case(arg1 = LOWERCASE_HEX, arg2 = LOWERCASE_MESSAGE),
        case(arg1 = SHORT_HEX, arg2 = SHORT_MESSAGE),
    ) { hex, message ->
        shouldThrowWithMessageTest<IllegalArgumentException>(message = message) {
            ColorValue(hex)
        }
    }

    withGivens(
        nameFn = { case -> "кратчайшая запись: ${case.arg2}" },
        case(arg1 = makeOpaqueColor(), arg2 = OPAQUE_HEX),
        case(arg1 = makeTranslucentColor(), arg2 = TRANSLUCENT_HEX),
        case(arg1 = makeLowestColor(), arg2 = TRANSPARENT_HEX),
    ) { color, expected ->
        shouldReturnTest(expected) {
            color.toHex()
        }
    }
})
