package io.github.nakulov.uidesign.runtime.json

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec
import kotlinx.serialization.SerializationException

class BaseSerializerSpec : BehaviorSpec({
    val serializer = makeShapeBaseSerializer()
    val json = makeShapeJson()

    shouldReturnTest(makeRegisteredBox(), options = TestOptions(name = "разбор: ключ — имя реализации")) {
        json.decodeFromString(serializer, REGISTERED_BOX_JSON)
    }

    shouldReturnTest(REGISTERED_BOX_JSON, options = TestOptions(name = "запись: ключ — имя реализации")) {
        json.encodeToString(serializer, makeRegisteredBox())
    }

    withGivens(
        nameFn = { case -> "ошибка разбора: ${case.arg1}" },
        case(arg1 = CIRCLE_BASE_JSON, arg2 = CIRCLE_NOT_REGISTERED_MESSAGE),
        case(arg1 = BOX_NAME_JSON, arg2 = BOX_NAME_MESSAGE),
    ) { text, message ->
        shouldThrowWithMessageTest<SerializationException>(message = message) {
            json.decodeFromString(serializer, text)
        }
    }

    shouldThrowWithMessageTest<SerializationException>(
        message = DOT_NOT_REGISTERED_MESSAGE,
        options = TestOptions(name = "запись незарегистрированной реализации — ошибка"),
    ) {
        json.encodeToString(serializer, makeUnregisteredDot())
    }
})
