package io.github.nakulov.uidesign.components.pressable

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.uidesign.components.pressable.definitions.PressableStates
import io.kotest.core.spec.style.BehaviorSpec

class PressableSpec : BehaviorSpec({
    val leaf = makeLeaf()

    shouldReturnTest(
        makePressable(leaf),
        options = TestOptions(name = "поля базовой модели и свои — по умолчанию, appearance сужен до control"),
    ) {
        Pressable(appearance = makeControl(), states = PressableStates(default = leaf))
    }
})
