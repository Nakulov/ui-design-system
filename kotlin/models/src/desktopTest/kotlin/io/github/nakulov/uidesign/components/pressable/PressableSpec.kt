package io.github.nakulov.uidesign.components.pressable

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.uidesign.components.pressable.definitions.PressableStates
import io.kotest.core.spec.style.BehaviorSpec

class PressableSpec : BehaviorSpec({
    val leaf = makeLeaf()

    shouldReturnTest(
        makeStates(leaf),
        options = TestOptions(name = "pressed и disabled по умолчанию — дерево default"),
    ) {
        PressableStates(default = leaf)
    }

    shouldReturnTest(
        makePressable(leaf),
        options = TestOptions(name = "поля базовой модели и свои — по умолчанию, appearance сужен до control"),
    ) {
        Pressable(appearance = makeControl(), states = PressableStates(default = leaf))
    }

    shouldThrowWithMessageTest<IllegalArgumentException>(
        message = MIXED_MESSAGE,
        options = TestOptions(name = "pressed другой реализации, чем default, — ошибка"),
    ) {
        PressableStates(default = leaf, pressed = makeOtherLeaf())
    }
})
