package io.github.nakulov.uidesign.runtime

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder

/** [JsonPayload] в JSON — его дерево без обёртки. Модели пишутся только в JSON: другой формат — ClassCastException. */
public object JsonPayloadSerializer : KSerializer<JsonPayload> {

    override val descriptor: SerialDescriptor = buildClassSerialDescriptor(
        serialName = "io.github.nakulov.uidesign.runtime.JsonPayload",
    )

    override fun serialize(encoder: Encoder, value: JsonPayload) {
        (encoder as JsonEncoder).encodeJsonElement(value.json)
    }

    override fun deserialize(decoder: Decoder): JsonPayload =
        JsonPayload(json = (decoder as JsonDecoder).decodeJsonElement())
}
