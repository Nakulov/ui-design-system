package io.github.nakulov.uidesign.generator.reading

import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.kotest.core.spec.style.BehaviorSpec

class NodeSpec : BehaviorSpec({
    shouldThrowWithMessageTest<IllegalStateException>(message = NODE_NO_TEXT_MESSAGE) {
        makeEmptyNode().getText(Constructs.NAME)
    }
    shouldThrowWithMessageTest<IllegalStateException>(message = NODE_NO_CHILD_MESSAGE) {
        makeEmptyNode().getChild(Constructs.ITEMS)
    }
})
