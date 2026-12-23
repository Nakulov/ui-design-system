package io.github.nakulov.uidesign.runtime

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.kotest.core.spec.style.BehaviorSpec
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

class PayloadSerializerSpec : BehaviorSpec({
    val json = makeRegisteredJson()

    shouldReturnTest(makeRegisteredPayload(), options = TestOptions(name = "разбор: тип из регистрации")) {
        json.decodeFromString(serializer<Payload>(), REGISTERED_PAYLOAD_JSON)
    }

    shouldReturnTest(REGISTERED_PAYLOAD_JSON, options = TestOptions(name = "запись: тип из регистрации")) {
        json.encodeToString(serializer<Payload>(), makeRegisteredPayload())
    }

    shouldThrowWithMessageTest<SerializationException>(
        message = NOT_REGISTERED_MESSAGE,
        options = TestOptions(name = "разбор без регистрации — ошибка с подсказкой"),
    ) {
        Json.decodeFromString(serializer<Payload>(), REGISTERED_PAYLOAD_JSON)
    }

    // `require` в сериализаторе kotlinx.serialization оборачивает в JsonEncodingException — наследника
    // IllegalArgumentException.
    shouldThrowTest<IllegalArgumentException>(options = TestOptions(name = "запись чужого типа — ошибка")) {
        json.encodeToString(serializer<Payload>(), makeForeignPayload())
    }
})
