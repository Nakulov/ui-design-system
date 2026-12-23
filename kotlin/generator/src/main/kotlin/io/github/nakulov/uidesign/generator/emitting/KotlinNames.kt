package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.MemberName
import io.github.nakulov.uidesign.generator.linking.Name

private const val RUNTIME = "runtime"
private const val JSON_RUNTIME = "json"
private const val SERIALIZATION = "kotlinx.serialization"
private const val SERIALIZABLE_CLASS = "Serializable"
private const val SERIAL_NAME_CLASS = "SerialName"
private const val SERIALIZER_FUNCTION = "serializer"
private const val SERIALIZER_SUFFIX = "Serializer"
private const val PLURAL = "s"
private const val JSON_PACKAGE = "kotlinx.serialization.json"
private const val JSON_CLASS = "Json"
private const val COMPOSE_RUNTIME_PACKAGE = "androidx.compose.runtime"
private const val COMPOSE_UI_PACKAGE = "androidx.compose.ui"
private const val COMPOSABLE_CLASS = "Composable"
private const val MODIFIER_CLASS = "Modifier"
private const val RENDERERS_SUFFIX = "Renderers"

// Пакет на сущность: `<база>.<слой>.<сущность в нижнем регистре>`, рукописные типы — в `<база>.runtime`, машинерия
// формата JSON — в `<база>.runtime.json`; свой сериализатор типа — объект `<Тип>Serializer` рядом с типом.
internal class KotlinNames(
    private val basePackage: String,
) {

    companion object {

        const val COLOR_VALUE = "ColorValue"
        const val PARAMETER = "T"
        const val NAME_FORMAT = "%N"
        const val STRING_FORMAT = "%S"
        const val ARGUMENT_FORMAT = "%N·=·%L"
        const val ENTRY = "UiDesignJson"
        const val CUSTOM_CLASS = "Custom"
        const val INTERACTION = "Interaction"

        val SERIALIZABLE = ClassName(SERIALIZATION, SERIALIZABLE_CLASS)
        val SERIAL_NAME = ClassName(SERIALIZATION, SERIAL_NAME_CLASS)
        val JSON = ClassName(JSON_PACKAGE, JSON_CLASS)
        val SERIALIZER = MemberName(SERIALIZATION, SERIALIZER_FUNCTION)
        val COMPOSABLE = ClassName(COMPOSE_RUNTIME_PACKAGE, COMPOSABLE_CLASS)
        val MODIFIER = ClassName(COMPOSE_UI_PACKAGE, MODIFIER_CLASS)

        fun toPascal(name: String): String = name.replaceFirstChar { char -> char.uppercaseChar() }

        fun toCamel(name: String): String = name.replaceFirstChar { char -> char.lowercaseChar() }
    }

    private val runtimePackage = "$basePackage.$RUNTIME"
    private val jsonPackage = "$runtimePackage.$JSON_RUNTIME"

    fun getPackage(name: Name): String {
        val entityPackage = name.entity
            .lowercase()
            .replace(oldChar = '/', newChar = '.')
        return "$basePackage.$entityPackage"
    }

    fun getClassName(name: Name): ClassName = ClassName(getPackage(name), name.simple)

    fun getRuntimeClass(simple: String): ClassName = ClassName(runtimePackage, simple)

    fun getJsonClass(simple: String): ClassName = ClassName(jsonPackage, simple)

    // `Appearance` и вариант `plain` — `AppearancePlainSerializer`: сериализатор поля, суженного до варианта.
    fun getSerializerName(name: Name, variant: String? = null): ClassName {
        val suffix = variant?.let { value -> toPascal(value) }
            .orEmpty()
        val simple = "${name.simple}$suffix$SERIALIZER_SUFFIX"
        return ClassName(getPackage(name), simple)
    }

    // Имя типа в ошибках разбора — путь контракта: `core/component/Component`.
    fun getSerialName(name: Name): String = "${name.entity}/${name.simple}"

    fun getRootClass(simple: String): ClassName = ClassName(basePackage, simple)

    // Интерфейс отрисовки базовой модели: `Component` → `ComponentRenderers` в пакете `Component`.
    fun getRenderersClass(name: Name): ClassName = ClassName(getPackage(name), "${name.simple}$RENDERERS_SUFFIX")

    // `component<T>()` у базовой модели `Component`.
    fun getBaseFunction(name: Name): MemberName = MemberName(getPackage(name), toCamel(name.simple))

    // `colorRoles(…)` у роли `ColorRole`, `icons(…)` у `Icon`.
    fun getRolesFunction(name: Name): MemberName {
        val simple = "${toCamel(name.simple)}$PLURAL"
        return MemberName(getPackage(name), simple)
    }
}
