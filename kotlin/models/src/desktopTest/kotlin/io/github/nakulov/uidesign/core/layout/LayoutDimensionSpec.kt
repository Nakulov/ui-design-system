package io.github.nakulov.uidesign.core.layout

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.uidesign.foundation.size.Size
import io.kotest.core.spec.style.BehaviorSpec

class LayoutDimensionSpec :
    BehaviorSpec({
        shouldReturnTest(makeBoundedDimension(), options = TestOptions(name = "max не меньше min")) {
            LayoutDimension(
                sizing = LayoutSizing.Fill,
                min = Size.Custom(value = LAYOUT_SMALL),
                max = Size.Custom(value = LAYOUT_LARGE),
            )
        }

        shouldThrowWithMessageTest<IllegalArgumentException>(
            message = "max: меньше min",
            options = TestOptions(name = "max меньше min"),
        ) {
            LayoutDimension(
                sizing = LayoutSizing.Fill,
                min = Size.Custom(value = LAYOUT_LARGE),
                max = Size.Custom(value = LAYOUT_SMALL),
            )
        }
    })
