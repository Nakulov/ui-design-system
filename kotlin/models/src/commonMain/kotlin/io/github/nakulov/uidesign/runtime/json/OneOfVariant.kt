package io.github.nakulov.uidesign.runtime.json

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlin.reflect.KClass
import kotlin.reflect.cast

/**
 * Вариант `oneOf` для [OneOfSerializer]: имя в JSON и вид записи (docs/project/contracts/format.md, «Запись
 * значений»).
 */
public sealed class OneOfVariant<T : Any>(
    public val name: String,
) {

    internal abstract fun isChosen(value: T): Boolean

    // `owner` — путь контракта `oneOf`: им называются ошибки записи варианта.
    internal abstract fun read(
        json: Json,
        data: JsonElement?,
        owner: String,
    ): T

    internal abstract fun toJson(json: Json, value: T): JsonElement

    protected fun requireData(data: JsonElement?, owner: String): JsonElement =
        data ?: throw SerializationException(message = "$owner: вариант «$name» с данными записывается объектом")

    /** Вариант без данных — строка с именем: `"xs2"`. */
    public class Empty<T : Any>(
        name: String,
        private val value: T,
    ) : OneOfVariant<T>(name) {

        override fun isChosen(value: T): Boolean = value == this.value

        override fun read(
            json: Json,
            data: JsonElement?,
            owner: String,
        ): T {
            if (data != null) {
                throw SerializationException(message = "$owner: вариант «$name» без данных записывается строкой")
            }
            return value
        }

        override fun toJson(json: Json, value: T): JsonElement = JsonPrimitive(name)
    }

    /** Вариант-объект — `{ "custom": { "value": 6 } }`: поля пишет сериализатор класса варианта. */
    public class Data<T : Any, V : T>(
        name: String,
        private val type: KClass<V>,
        private val serializer: KSerializer<V>,
    ) : OneOfVariant<T>(name) {

        override fun isChosen(value: T): Boolean = type.isInstance(value)

        override fun read(
            json: Json,
            data: JsonElement?,
            owner: String,
        ): T = json.decodeFromJsonElement(serializer, requireData(data, owner))

        override fun toJson(json: Json, value: T): JsonElement = buildJsonObject {
            put(key = name, element = json.encodeToJsonElement(serializer, type.cast(value)))
        }
    }

    /** Вариант с одним значением — `{ "fixed": "m" }`: класс варианта хранит его в поле `value`. */
    public class Value<T : Any, V : T, I>(
        name: String,
        private val type: KClass<V>,
        private val serializer: KSerializer<I>,
        private val variantFunction: (I) -> V,
        private val valueFunction: (V) -> I,
    ) : OneOfVariant<T>(name) {

        override fun isChosen(value: T): Boolean = type.isInstance(value)

        override fun read(
            json: Json,
            data: JsonElement?,
            owner: String,
        ): T = variantFunction(json.decodeFromJsonElement(serializer, requireData(data, owner)))

        override fun toJson(json: Json, value: T): JsonElement = buildJsonObject {
            put(key = name, element = json.encodeToJsonElement(serializer, valueFunction(type.cast(value))))
        }
    }
}
