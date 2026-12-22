package io.github.nakulov.uidesign.runtime

import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.kotest.core.spec.style.BehaviorSpec
import kotlinx.serialization.json.JsonNull

class JsonPayloadSpec : BehaviorSpec({
    shouldThrowWithMessageTest<IllegalArgumentException>(message = NULL_PAYLOAD_MESSAGE) {
        JsonPayload(json = JsonNull)
    }
})
