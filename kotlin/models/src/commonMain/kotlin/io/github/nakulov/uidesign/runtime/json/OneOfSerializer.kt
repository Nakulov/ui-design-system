package io.github.nakulov.uidesign.runtime.json

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder

/**
 * Запись `oneOf` (docs/project/contracts/format.md, «Запись значений»): вариант без данных — строкой, с данными —
 * объектом с одним ключом. Генератор выпускает наследника на каждый `oneOf` и на каждое сужение поля до варианта.
 */
public open class OneOfSerializer<T : Any>(
    serialName: String,
    private val variants: List<OneOfVariant<T>>,
) : KSerializer<T> {

    override val descriptor: SerialDescriptor = buildClassSerialDescriptor(serialName)

    // Модели записываются только в JSON: другой формат — ClassCastException на приведении.
    override fun serialize(encoder: Encoder, value: T) {
        val json = encoder as JsonEncoder
        val variant = variants.first { variant -> variant.isChosen(value) }
        json.encodeJsonElement(variant.toJson(json.json, value))
    }

    override fun deserialize(decoder: Decoder): T {
        val json = decoder as JsonDecoder
        val owner = descriptor.serialName
        val (name, data) = readWrapper(json.decodeJsonElement(), owner)
        val variant = variants.firstOrNull { variant -> variant.name == name }
            ?: throw SerializationException(message = "$owner: незнакомый вариант «$name»")
        return variant.read(
            json.json,
            data,
            owner,
        )
    }
}
