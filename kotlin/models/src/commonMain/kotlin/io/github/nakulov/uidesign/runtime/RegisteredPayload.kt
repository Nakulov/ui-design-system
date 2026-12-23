package io.github.nakulov.uidesign.runtime

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlin.reflect.KClass
import kotlin.reflect.cast

// Сериализатор типа приложения под общим типом Payload: так его находит PayloadSerializer.
internal class RegisteredPayload<P : Payload>(
    private val type: KClass<P>,
    private val serializer: KSerializer<P>,
) : KSerializer<Payload> {

    override val descriptor: SerialDescriptor = serializer.descriptor

    override fun serialize(encoder: Encoder, value: Payload) {
        require(type.isInstance(value)) {
            "payload: ${value::class.simpleName} — не зарегистрированный тип ${type.simpleName}"
        }
        encoder.encodeSerializableValue(serializer, type.cast(value))
    }

    override fun deserialize(decoder: Decoder): P = decoder.decodeSerializableValue(serializer)
}
