package io.github.nakulov.uidesign.runtime

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

/**
 * Данные приложения без своего типа — дерево JSON как есть: для образцов и приложений без моделей `payload`
 * (docs/project/contracts/format.md, «Примитивные типы»). `null` не используется: необязательное поле без данных
 * не указывается.
 */
@Serializable(with = JsonPayloadSerializer::class)
public data class JsonPayload(
    public val json: JsonElement,
) : Payload {

    init {
        require(json != JsonNull) { "payload: null не используется" }
    }
}
