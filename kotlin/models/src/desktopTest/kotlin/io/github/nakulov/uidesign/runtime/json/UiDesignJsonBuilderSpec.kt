package io.github.nakulov.uidesign.runtime.json

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.withGivens
import io.github.nakulov.uidesign.runtime.ColorValue
import io.github.nakulov.uidesign.runtime.ColorValueSerializer
import io.github.nakulov.uidesign.runtime.JsonPayload
import io.github.nakulov.uidesign.runtime.Payload
import io.kotest.core.spec.style.BehaviorSpec
import kotlinx.serialization.SerializationException
import kotlinx.serialization.serializer

class UiDesignJsonBuilderSpec : BehaviorSpec({
    shouldThrowWithMessageTest<IllegalArgumentException>(message = REPEATED_IMPLEMENTATION_MESSAGE) {
        makeBoxBuilder().implementation(
            base = Shape::class,
            type = Shape.Box::class,
            serializer = serializer<Shape.Box>(),
        )
    }

    withGivens(
        nameFn = { case -> "ошибка регистрации ролей: ${case.arg3}" },
        case(arg1 = makeToneBuilder(), arg2 = listOf(makeWarm()), arg3 = REPEATED_SCALE_MESSAGE),
        case(arg1 = UiDesignJsonBuilder(), arg2 = listOf(makeWarm(), makeWarm()), arg3 = REPEATED_NAMES_MESSAGE),
        case(arg1 = UiDesignJsonBuilder(), arg2 = listOf(makeBuilderCustomName()), arg3 = CUSTOM_NAME_MESSAGE),
    ) { builder, roles, message ->
        shouldThrowWithMessageTest<IllegalArgumentException>(message = message) {
            builder.roles(
                type = Tone::class,
                scale = TONE_SCALE,
                roles = roles,
            )
        }
    }

    shouldThrowTest<SerializationException>(
        options = TestOptions(name = "незнакомый ключ в реализации — ошибка разбора"),
    ) {
        makeShapeJson().decodeFromString(makeShapeBaseSerializer(), UNKNOWN_KEY_BOX_JSON)
    }

    shouldThrowWithMessageTest<IllegalArgumentException>(message = REPEATED_PAYLOAD_MESSAGE) {
        makePayloadBuilder().payload<JsonPayload>()
    }

    shouldReturnTest(
        makeBuilderPayload(),
        options = TestOptions(name = "payload<P>(): поле payload разбирается типом P"),
    ) {
        makePayloadBuilder().build()
            .decodeFromString(serializer<Payload>(), BUILDER_PAYLOAD_JSON)
    }

    shouldReturnTest(
        ColorValueSerializer,
        options = TestOptions(name = "serializersModule: свои правила попадают в Json"),
    ) {
        makeExtendedJson().serializersModule
            .getContextual(ColorValue::class)
    }
})
