package io.github.nakulov.uidesign.runtime.json

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

class RoleSerializerSpec : BehaviorSpec({
    val serializer = makeToneSerializer()
    val json = makeToneJson()

    withGivens(
        nameFn = { case -> "разбор: ${case.arg1}" },
        case(arg1 = WARM_JSON, arg2 = makeWarm()),
        case(arg1 = CUSTOM_TONE_JSON, arg2 = makeCustomTone()),
    ) { text, expected ->
        shouldReturnTest(expected) {
            json.decodeFromString(serializer, text)
        }
    }

    withGivens(
        nameFn = { case -> "запись: ${case.arg2}" },
        case(arg1 = makeWarm(), arg2 = WARM_JSON),
        case(arg1 = makeCustomTone(), arg2 = CUSTOM_TONE_JSON),
    ) { tone, expected ->
        shouldReturnTest(expected) {
            json.encodeToString(serializer, tone)
        }
    }

    withGivens(
        nameFn = { case -> "ошибка разбора: ${case.arg1}" },
        case(arg1 = COLD_JSON, arg2 = COLD_MESSAGE),
        case(arg1 = WARM_AS_OBJECT_JSON, arg2 = WARM_AS_OBJECT_MESSAGE),
    ) { text, message ->
        shouldThrowWithMessageTest<SerializationException>(message = message) {
            json.decodeFromString(serializer, text)
        }
    }

    shouldThrowWithMessageTest<SerializationException>(
        message = CUSTOM_NOT_ALLOWED_MESSAGE,
        options = TestOptions(name = "custom у шкалы без величин вне ролей — ошибка"),
    ) {
        makePlainToneJson().decodeFromString(serializer, CUSTOM_TONE_JSON)
    }

    shouldThrowWithMessageTest<SerializationException>(
        message = OTHER_MESSAGE,
        options = TestOptions(name = "запись незарегистрированной роли — ошибка"),
    ) {
        json.encodeToString(serializer, makeOtherTone())
    }

    shouldThrowWithMessageTest<SerializationException>(
        message = NO_ROLES_MESSAGE,
        options = TestOptions(name = "разбор без ролей — ошибка"),
    ) {
        Json.decodeFromString(serializer, WARM_JSON)
    }

    shouldThrowWithMessageTest<SerializationException>(
        message = NO_ROLES_MESSAGE,
        options = TestOptions(name = "запись без ролей — ошибка"),
    ) {
        Json.encodeToString(serializer, makeWarm())
    }
})
