package io.github.nakulov.uidesign.runtime

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.kotest.core.spec.style.BehaviorSpec
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

class JsonPayloadSerializerSpec : BehaviorSpec({
    shouldReturnTest(makeTreePayload(), options = TestOptions(name = "разбор: дерево JSON как есть")) {
        Json.decodeFromString(serializer<JsonPayload>(), TREE_JSON)
    }

    shouldReturnTest(TREE_JSON, options = TestOptions(name = "запись: дерево JSON как есть")) {
        Json.encodeToString(serializer<JsonPayload>(), makeTreePayload())
    }
})
