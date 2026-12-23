package io.github.nakulov.uidesign.runtime

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowTest
import io.kotest.core.spec.style.BehaviorSpec
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer

class ColorValueSerializerSpec : BehaviorSpec({
    shouldReturnTest(SERIALIZED_COLOR_JSON, options = TestOptions(name = "запись: строка #RRGGBBAA")) {
        Json.encodeToString(serializer<ColorValue>(), makeSerializedColor())
    }

    shouldReturnTest(makeSerializedColor(), options = TestOptions(name = "разбор: строка #RRGGBBAA")) {
        Json.decodeFromString(serializer<ColorValue>(), SERIALIZED_COLOR_JSON)
    }

    // Ошибку разбора строки kotlinx.serialization оборачивает в JsonDecodingException —
    // наследника IllegalArgumentException.
    shouldThrowTest<IllegalArgumentException>(options = TestOptions(name = "разбор: нижний регистр — ошибка")) {
        Json.decodeFromString(serializer<ColorValue>(), LOWERCASE_COLOR_JSON)
    }
})
