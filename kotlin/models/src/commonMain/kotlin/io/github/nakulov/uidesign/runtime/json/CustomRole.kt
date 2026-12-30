package io.github.nakulov.uidesign.runtime.json

import io.github.nakulov.uidesign.runtime.Role
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement

/**
 * Величина вне ролей у шкалы с `"custom": true` (docs/project/contracts/format.md, «Открытые шкалы»): в JSON —
 * `{ "custom": <величина> }`. Её передаёт сгенерированная функция регистрации ролей шкалы.
 */
public class CustomRole<R : Role, I>(
    private val serializer: KSerializer<I>,
    private val roleFunction: (I) -> R,
    private val valueFunction: (R) -> I,
) {

    public companion object {

        public const val NAME: String = "custom"
    }

    internal fun read(json: Json, data: JsonElement): R = roleFunction(json.decodeFromJsonElement(serializer, data))

    internal fun toJson(json: Json, role: R): JsonElement = json.encodeToJsonElement(serializer, valueFunction(role))
}
