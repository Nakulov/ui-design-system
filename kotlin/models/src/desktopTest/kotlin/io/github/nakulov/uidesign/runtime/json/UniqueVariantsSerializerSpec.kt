package io.github.nakulov.uidesign.runtime.json

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class UniqueVariantsSerializerSpec : BehaviorSpec({
    val serializer = makeUniqueShapesSerializer()

    shouldReturnTest(makeUniqueShapes(), options = TestOptions(name = "разбор: разные варианты — множество")) {
        Json.decodeFromString(serializer, UNIQUE_SHAPES_JSON)
    }

    shouldReturnTest(UNIQUE_SHAPES_JSON, options = TestOptions(name = "запись: множество — массив")) {
        Json.encodeToString(serializer, makeUniqueShapes())
    }

    withGivens(
        nameFn = { case -> "ошибка разбора: ${case.arg1}" },
        case(arg1 = SAME_DOTS_JSON, arg2 = SAME_DOTS_MESSAGE),
        case(arg1 = SAME_BOXES_JSON, arg2 = SAME_BOXES_MESSAGE),
    ) { text, message ->
        shouldThrowWithMessageTest<SerializationException>(message = message) {
            Json.decodeFromString(serializer, text)
        }
    }
})
