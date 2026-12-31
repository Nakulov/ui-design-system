package io.github.nakulov.uidesign.runtime.json

import io.github.nakulov.uidesign.runtime.Payload
import io.github.nakulov.uidesign.runtime.RegisteredPayload
import io.github.nakulov.uidesign.runtime.Role
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.SerializersModuleBuilder
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.serializer
import kotlin.reflect.KClass

/**
 * Регистрация продукта для разбора моделей из JSON: реализации базовой модели, роли открытых шкал, тип `payload`.
 * Повтор и занятое имя — [IllegalArgumentException] при сборке `UiDesignJson`. Ошибки разбора и записи —
 * `SerializationException`, наследник [IllegalArgumentException]: достаточно одного `catch`.
 */
public class UiDesignJsonBuilder internal constructor() {

    private val implementations = mutableSetOf<String>()
    private val scales = mutableSetOf<KClass<*>>()
    private val moduleConsumers = mutableListOf<(SerializersModuleBuilder) -> Unit>()

    private var hasPayload = false

    /** Реализация базовой модели [base]: имя в JSON — `serialName` сериализатора, `@SerialName` класса. */
    public fun <B : Any, T : B> implementation(
        base: KClass<B>,
        type: KClass<T>,
        serializer: KSerializer<T>,
    ) {
        val name = serializer.descriptor
            .serialName
        require(name !in implementations) { "реализация «$name» уже зарегистрирована" }
        implementations.add(name)
        moduleConsumers.add { module -> module.polymorphic(base) { subclass(type, serializer) } }
    }

    /**
     * Роли открытой шкалы [type]; [scale] — путь контракта шкалы, им называются ошибки; [custom] — величина вне ролей,
     * если шкала её разрешает.
     */
    public fun <R : Role> roles(
        type: KClass<R>,
        scale: String,
        roles: List<R>,
        custom: CustomRole<R, *>? = null,
    ) {
        val names = roles.map { role -> role.name }
        val repeated = names.groupingBy { name -> name }
            .eachCount()
            .filterValues { count -> count > 1 }
            .keys
        require(type !in scales) { "$scale: роли уже зарегистрированы" }
        require(repeated.isEmpty()) { "$scale: имена ролей повторяются — ${repeated.joinToString()}" }
        require(CustomRole.NAME !in names) { "$scale: имя роли «${CustomRole.NAME}» занято" }
        scales.add(type)
        val registered = RegisteredRoles(
            scale,
            roles,
            custom,
        )
        moduleConsumers.add { module -> module.contextual(type, registered) }
    }

    /** Тип данных приложения в полях `payload`: без регистрации `payload` в JSON — ошибка разбора. */
    public inline fun <reified P : Payload> payload() {
        payload(P::class, serializer<P>())
    }

    /** То же, что `payload<P>()`, с явным сериализатором. */
    public fun <P : Payload> payload(type: KClass<P>, serializer: KSerializer<P>) {
        require(!hasPayload) { "payload: тип уже зарегистрирован" }
        hasPayload = true
        moduleConsumers.add { module -> module.contextual(Payload::class, RegisteredPayload(type, serializer)) }
    }

    /** Запасной выход: свои правила `SerializersModule` поверх регистрации. */
    public fun serializersModule(moduleConsumer: SerializersModuleBuilder.() -> Unit) {
        val module = SerializersModule(moduleConsumer)
        moduleConsumers.add { builder -> builder.include(module) }
    }

    internal fun build(): Json {
        val module = SerializersModule {
            moduleConsumers.forEach { consumer -> consumer(this) }
        }
        return Json {
            // Строгий разбор до #354: незнакомый ключ и неверное значение — ошибки, а не значения по умолчанию.
            ignoreUnknownKeys = false
            coerceInputValues = false
            // Пришедший null у необязательного поля — «не передано»; запись — без null (format.md, «Запись значений»).
            explicitNulls = false
            // Запись не зависит от значений по умолчанию читателя другой версии.
            encodeDefaults = true
            serializersModule = module
        }
    }
}
