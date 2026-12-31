package io.github.nakulov.uidesign.runtime.json

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Массив с `uniqueVariants` (docs/project/contracts/format.md, «Массивы»): каждый вариант `oneOf` — не более одного
 * раза. Повтор проверяется до сбора множества: равные элементы оно схлопнуло бы молча. Генератор ставит этот
 * сериализатор на такие поля.
 */
public class UniqueVariantsSerializer<T : Any>(
    private val itemSerializer: KSerializer<T>,
) : KSerializer<Set<T>> {

    private val listSerializer = ListSerializer(itemSerializer)

    override val descriptor: SerialDescriptor = listSerializer.descriptor

    override fun serialize(encoder: Encoder, value: Set<T>) {
        encoder.encodeSerializableValue(listSerializer, value.toList())
    }

    override fun deserialize(decoder: Decoder): Set<T> {
        val items = decoder.decodeSerializableValue(listSerializer)
        // Вариант — это класс элемента: у каждого варианта `oneOf` он свой.
        val repeated = items.groupingBy { item -> item::class.simpleName }
            .eachCount()
            .filterValues { count -> count > 1 }
            .keys
        if (repeated.isNotEmpty()) {
            val owner = itemSerializer.descriptor
                .serialName
            throw SerializationException(message = "$owner: варианты повторяются — ${repeated.joinToString()}")
        }
        return items.toSet()
    }
}
