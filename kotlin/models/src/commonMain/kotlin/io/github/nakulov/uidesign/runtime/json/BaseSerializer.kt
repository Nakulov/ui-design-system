package io.github.nakulov.uidesign.runtime.json

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.buildJsonObject
import kotlin.reflect.KClass

/**
 * Ссылка на базовую модель (docs/project/contracts/format.md, «Запись значений»): объект с одним ключом — именем
 * реализации. Реализации берутся из зарегистрированных в `UiDesignJson`; генератор выпускает наследника на `base`.
 */
public open class BaseSerializer<B : Any>(
    serialName: String,
    private val baseClass: KClass<B>,
) : KSerializer<B> {

    override val descriptor: SerialDescriptor = buildClassSerialDescriptor(serialName)

    // Модели записываются только в JSON: другой формат — ClassCastException на приведении.
    override fun serialize(encoder: Encoder, value: B) {
        val json = encoder as JsonEncoder
        val serializer = json.serializersModule
            .getPolymorphic(baseClass, value)
            ?: throw SerializationException(
                message = "${descriptor.serialName}: ${value::class.simpleName} не зарегистрирован",
            )
        val data = json.json
            .encodeToJsonElement(serializer, value)
        val name = serializer.descriptor
            .serialName
        json.encodeJsonElement(buildJsonObject { put(key = name, element = data) })
    }

    override fun deserialize(decoder: Decoder): B {
        val json = decoder as JsonDecoder
        val owner = descriptor.serialName
        val (name, data) = readWrapper(json.decodeJsonElement(), owner)
        val serializer = json.serializersModule
            .getPolymorphic(baseClass, name)
            ?: throw SerializationException(message = "$owner: «$name» не зарегистрирован")
        val fields = data ?: throw SerializationException(message = "$owner: «$name» записывается объектом")
        return json.json
            .decodeFromJsonElement(serializer, fields)
    }
}
