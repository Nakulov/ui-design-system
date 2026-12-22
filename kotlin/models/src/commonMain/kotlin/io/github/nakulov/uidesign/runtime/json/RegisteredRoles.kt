package io.github.nakulov.uidesign.runtime.json

import io.github.nakulov.uidesign.runtime.Role
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

// Роли продукта одной шкалы: имя в JSON ↔ роль; величина вне ролей — объектом `custom`, если шкала её разрешает.
internal class RegisteredRoles<R : Role>(
    private val scale: String,
    roles: List<R>,
    private val custom: CustomRole<R, *>?,
) : KSerializer<R> {

    override val descriptor: SerialDescriptor = buildClassSerialDescriptor(serialName = "roles.$scale")

    private val byName = roles.associateBy { role -> role.name }

    // Модели записываются только в JSON: другой формат — ClassCastException на приведении.
    override fun serialize(encoder: Encoder, value: R) {
        val json = encoder as JsonEncoder
        json.encodeJsonElement(write(json, value))
    }

    override fun deserialize(decoder: Decoder): R {
        val json = decoder as JsonDecoder
        val (name, data) = readWrapper(json.decodeJsonElement(), owner = scale)
        return when {
            data == null -> byName[name] ?: throw SerializationException(message = "$scale: незнакомая роль «$name»")
            name == CustomRole.NAME && custom != null -> custom.read(json.json, data)
            else -> throw SerializationException(message = "$scale: роль «$name» записывается строкой")
        }
    }

    private fun write(json: JsonEncoder, value: R): JsonElement {
        val name = value.name
        return when {
            name == CustomRole.NAME && custom != null -> buildJsonObject {
                put(key = name, element = custom.write(json.json, value))
            }

            byName[name] == value -> JsonPrimitive(value = name)

            else -> throw SerializationException(message = "$scale: роль «$name» не зарегистрирована")
        }
    }
}
