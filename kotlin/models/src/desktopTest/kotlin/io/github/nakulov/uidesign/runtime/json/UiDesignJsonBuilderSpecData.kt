package io.github.nakulov.uidesign.runtime.json

import io.github.nakulov.uidesign.runtime.ColorValue
import io.github.nakulov.uidesign.runtime.ColorValueSerializer
import io.github.nakulov.uidesign.runtime.JsonPayload
import io.github.nakulov.uidesign.runtime.Payload
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.serializer

const val BUILDER_SCALE = "Tone"
const val BUILDER_WARM = "warm"
const val BUILDER_LEVEL = 1
const val BUILDER_PAYLOAD_JSON = """{"sku":"A1"}"""
const val REPEATED_IMPLEMENTATION_MESSAGE = "реализация «Box» уже зарегистрирована"
const val REPEATED_SCALE_MESSAGE = "Tone: роли уже зарегистрированы"
const val REPEATED_NAMES_MESSAGE = "Tone: имена ролей повторяются — warm"
const val CUSTOM_NAME_MESSAGE = "Tone: имя роли «custom» занято"
const val REPEATED_PAYLOAD_MESSAGE = "payload: тип уже зарегистрирован"

fun makeBoxBuilder(): UiDesignJsonBuilder {
    val builder = UiDesignJsonBuilder()
    builder.implementation(
        base = Shape::class,
        type = Shape.Box::class,
        serializer = serializer<Shape.Box>(),
    )
    return builder
}

fun makeToneBuilder(): UiDesignJsonBuilder {
    val builder = UiDesignJsonBuilder()
    builder.roles(
        type = Tone::class,
        scale = BUILDER_SCALE,
        roles = listOf(makeBuilderWarm()),
    )
    return builder
}

fun makePayloadBuilder(): UiDesignJsonBuilder {
    val builder = UiDesignJsonBuilder()
    builder.payload<JsonPayload>()
    return builder
}

fun makeExtendedJson(): Json {
    val builder = UiDesignJsonBuilder()
    builder.serializersModule { contextual(kClass = ColorValue::class, serializer = ColorValueSerializer) }
    return builder.build()
}

fun makeBuilderWarm(): Tone {
    return Tone.Named(name = BUILDER_WARM, level = BUILDER_LEVEL)
}

fun makeBuilderCustomName(): Tone {
    return Tone.Named(name = CustomRole.NAME, level = BUILDER_LEVEL)
}

fun makeBuilderPayload(): Payload {
    return JsonPayload(json = buildJsonObject { put(key = "sku", value = "A1") })
}
