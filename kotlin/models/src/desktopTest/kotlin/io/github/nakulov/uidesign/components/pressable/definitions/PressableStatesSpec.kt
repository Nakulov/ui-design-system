package io.github.nakulov.uidesign.components.pressable.definitions

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.kotest.core.spec.style.BehaviorSpec

class PressableStatesSpec : BehaviorSpec({
    val leaf = makeLeaf()

    shouldReturnTest(
        makeStates(leaf),
        options = TestOptions(name = "pressed и disabled по умолчанию — дерево default"),
    ) {
        PressableStates(default = leaf)
    }

    shouldThrowWithMessageTest<IllegalArgumentException>(
        message = MIXED_MESSAGE,
        options = TestOptions(name = "pressed другой реализации, чем default, — ошибка"),
    ) {
        PressableStates(default = leaf, pressed = makeOtherLeaf())
    }
})
