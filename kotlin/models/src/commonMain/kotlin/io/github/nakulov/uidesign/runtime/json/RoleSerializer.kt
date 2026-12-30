package io.github.nakulov.uidesign.runtime.json

import io.github.nakulov.uidesign.runtime.Role
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.modules.SerializersModule
import kotlin.reflect.KClass

/**
 * Ссылка на открытую шкалу (docs/project/contracts/format.md, «Типы в коде»): роли берутся из зарегистрированных в
 * `UiDesignJson`. Генератор выпускает наследника на каждый контракт `role`.
 */
public open class RoleSerializer<R : Role>(
    serialName: String,
    private val roleClass: KClass<R>,
) : KSerializer<R> {

    override val descriptor: SerialDescriptor = buildClassSerialDescriptor(serialName)

    override fun serialize(encoder: Encoder, value: R) {
        encoder.encodeSerializableValue(findRoles(encoder.serializersModule), value)
    }

    override fun deserialize(decoder: Decoder): R =
        decoder.decodeSerializableValue(findRoles(decoder.serializersModule))

    private fun findRoles(module: SerializersModule): KSerializer<R> = module.getContextual(roleClass)
        ?: throw SerializationException(message = "${descriptor.serialName}: роли не зарегистрированы")
}
