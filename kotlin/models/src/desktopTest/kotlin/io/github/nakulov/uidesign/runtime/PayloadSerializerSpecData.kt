package io.github.nakulov.uidesign.runtime

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.serializer

const val REGISTERED_PAYLOAD_JSON = """{"sku":"A1"}"""
const val NOT_REGISTERED_MESSAGE =
    "payload: тип данных приложения не зарегистрирован — UiDesignJson { payload<…>() }"

fun makeRegisteredJson(): Json {
    return Json {
        serializersModule = SerializersModule {
            contextual(
                kClass = Payload::class,
                serializer = RegisteredPayload(type = JsonPayload::class, serializer = serializer<JsonPayload>()),
            )
        }
    }
}

fun makeRegisteredPayload(): Payload {
    return JsonPayload(json = buildJsonObject { put(key = "sku", value = "A1") })
}

fun makeForeignPayload(): Payload {
    return object : Payload {}
}
