package io.github.nakulov.uidesign.runtime.json

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.withGivens
import io.github.nakulov.uidesign.runtime.ColorValue
import io.github.nakulov.uidesign.runtime.ColorValueSerializer
import io.github.nakulov.uidesign.runtime.JsonPayload
import io.github.nakulov.uidesign.runtime.Payload
import io.kotest.core.spec.style.BehaviorSpec
import kotlinx.serialization.serializer

class UiDesignJsonBuilderSpec : BehaviorSpec({
    shouldThrowWithMessageTest<IllegalArgumentException>(message = REPEATED_IMPLEMENTATION_MESSAGE) {
        makeBoxBuilder().implementation(
            base = Shape::class,
            type = Shape.Box::class,
            serializer = serializer<Shape.Box>(),
        )
    }

    shouldThrowWithMessageTest<IllegalArgumentException>(message = REPEATED_SCALE_MESSAGE) {
        makeToneBuilder().roles(
            type = Tone::class,
            scale = BUILDER_SCALE,
            roles = listOf(makeBuilderWarm()),
        )
    }

    withGivens(
        nameFn = { case -> "ошибка регистрации ролей: ${case.arg2}" },
        case(arg1 = listOf(makeBuilderWarm(), makeBuilderWarm()), arg2 = REPEATED_NAMES_MESSAGE),
        case(arg1 = listOf(makeBuilderCustomName()), arg2 = CUSTOM_NAME_MESSAGE),
    ) { roles, message ->
        shouldThrowWithMessageTest<IllegalArgumentException>(message = message) {
            UiDesignJsonBuilder().roles(
                type = Tone::class,
                scale = BUILDER_SCALE,
                roles = roles,
            )
        }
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
