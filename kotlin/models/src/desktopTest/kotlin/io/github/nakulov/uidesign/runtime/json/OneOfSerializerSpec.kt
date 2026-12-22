package io.github.nakulov.uidesign.runtime.json

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class OneOfSerializerSpec : BehaviorSpec({
    val serializer = makeShapeSerializer()

    withGivens(
        nameFn = { case -> "разбор: ${case.arg1}" },
        case(arg1 = DOT_JSON, arg2 = makeDot()),
        case(arg1 = BOX_JSON, arg2 = makeBox()),
        case(arg1 = LABEL_JSON, arg2 = makeLabel()),
    ) { text, expected ->
        shouldReturnTest(expected) {
            Json.decodeFromString(serializer, text)
        }
    }

    withGivens(
        nameFn = { case -> "запись: ${case.arg2}" },
        case(arg1 = makeDot(), arg2 = DOT_JSON),
        case(arg1 = makeBox(), arg2 = BOX_JSON),
        case(arg1 = makeLabel(), arg2 = LABEL_JSON),
    ) { shape, expected ->
        shouldReturnTest(expected) {
            Json.encodeToString(serializer, shape)
        }
    }

    withGivens(
        nameFn = { case -> "ошибка разбора: ${case.arg1}" },
        case(arg1 = DOT_AS_OBJECT_JSON, arg2 = DOT_AS_OBJECT_MESSAGE),
        case(arg1 = BOX_AS_STRING_JSON, arg2 = BOX_AS_STRING_MESSAGE),
        case(arg1 = CIRCLE_JSON, arg2 = CIRCLE_MESSAGE),
        case(arg1 = NUMBER_JSON, arg2 = NUMBER_MESSAGE),
        case(arg1 = TWO_KEYS_JSON, arg2 = TWO_KEYS_MESSAGE),
    ) { text, message ->
        shouldThrowWithMessageTest<SerializationException>(message = message) {
            Json.decodeFromString(serializer, text)
        }
    }
})
