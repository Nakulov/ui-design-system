package io.github.nakulov.uidesign.runtime.json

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
        nameFn = { case -> "ошибка разбора: ${case.arg2} — ${case.arg3}" },
        case(arg1 = json, arg2 = COLD_JSON, arg3 = COLD_MESSAGE),
        case(arg1 = json, arg2 = WARM_AS_OBJECT_JSON, arg3 = WARM_AS_OBJECT_MESSAGE),
        case(arg1 = makePlainToneJson(), arg2 = CUSTOM_TONE_JSON, arg3 = CUSTOM_NOT_ALLOWED_MESSAGE),
        case(arg1 = Json, arg2 = WARM_JSON, arg3 = NO_ROLES_MESSAGE),
    ) { toneJson, text, message ->
        shouldThrowWithMessageTest<SerializationException>(message = message) {
            toneJson.decodeFromString(serializer, text)
        }
    }

    withGivens(
        nameFn = { case -> "ошибка записи: ${case.arg2} — ${case.arg3}" },
        case(arg1 = json, arg2 = makeOtherTone(), arg3 = OTHER_MESSAGE),
        case(arg1 = json, arg2 = makeForeignWarm(), arg3 = FOREIGN_WARM_MESSAGE),
        case(arg1 = Json, arg2 = makeWarm(), arg3 = NO_ROLES_MESSAGE),
    ) { toneJson, tone, message ->
        shouldThrowWithMessageTest<SerializationException>(message = message) {
            toneJson.encodeToString(serializer, tone)
        }
    }
})
