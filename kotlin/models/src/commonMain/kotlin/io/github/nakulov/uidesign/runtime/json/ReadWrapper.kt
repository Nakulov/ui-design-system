package io.github.nakulov.uidesign.runtime.json

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

// Запись с именем (format.md, «Запись значений»): строка — имя без данных, объект с одним ключом — имя и данные.
internal fun readWrapper(element: JsonElement, owner: String): Pair<String, JsonElement?> = when {
    element is JsonPrimitive && element.isString -> element.content to null

    element is JsonObject && element.size == 1 ->
        element.entries
            .single()
            .toPair()

    else -> throw SerializationException(
        message = "$owner: ожидается строка или объект с одним ключом, а не $element",
    )
}
