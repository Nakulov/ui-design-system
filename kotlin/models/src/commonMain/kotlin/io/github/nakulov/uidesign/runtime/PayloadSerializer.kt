package io.github.nakulov.uidesign.runtime

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.modules.SerializersModule

private const val NOT_REGISTERED =
    "payload: тип данных приложения не зарегистрирован — UiDesignJson { payload<…>() }"

/**
 * `payload` в JSON — сериализатором типа приложения из `UiDesignJson { payload<…>() }`: признака типа в JSON нет
 * (docs/project/contracts/format.md, «Примитивные типы»).
 */
public object PayloadSerializer : KSerializer<Payload> {

    override val descriptor: SerialDescriptor = buildClassSerialDescriptor(
        serialName = "io.github.nakulov.uidesign.runtime.Payload",
    )

    override fun serialize(encoder: Encoder, value: Payload) {
        encoder.encodeSerializableValue(findSerializer(encoder.serializersModule), value)
    }

    override fun deserialize(decoder: Decoder): Payload =
        decoder.decodeSerializableValue(findSerializer(decoder.serializersModule))

    private fun findSerializer(module: SerializersModule): KSerializer<Payload> =
        module.getContextual(Payload::class) ?: throw SerializationException(NOT_REGISTERED)
}
