package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.MemberName
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.reading.Constructs

private const val RUNTIME = "runtime"
private const val JSON_RUNTIME = "json"
private const val DOCUMENTATION_RUNTIME = "documentation"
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
private const val CONTEXT_SUFFIX = "RenderContext"
private const val CALLS_SUFFIX = "RenderCalls"
private const val BRIDGE_SUFFIX = "RenderersBridge"
private const val SPEC_SUFFIX = "RenderersSpec"
private const val KOTEST_STYLE_PACKAGE = "io.kotest.core.spec.style"
private const val BEHAVIOR_SPEC_CLASS = "BehaviorSpec"
private const val BOOLEAN_PREFIX = "is"
private const val WORD_FORMAT = "_$0"
private val WORD_START = Regex(pattern = "[A-Z]")

// Пакет на каталог файла контракта от contracts/: `<база>.<каталог в нижнем регистре через точку>`, рукописные
// типы — в `<база>.runtime`, машинерия формата JSON — в `<база>.runtime.json`, аннотации документации —
// в `<база>.runtime.documentation`; свой сериализатор типа — объект `<Тип>Serializer` рядом с типом.
internal class KotlinNames(
    private val basePackage: String,
) {

    companion object {

        const val COLOR_VALUE = "ColorValue"
        const val PARAMETER = "T"
        const val NAME_FORMAT = "%N"
        const val STRING_FORMAT = "%S"
        const val LITERAL_FORMAT = "%L"
        const val ARGUMENT_FORMAT = "%N·=·%L"
        const val ARGUMENT_SEPARATOR = ",·"
        const val ENTRY = "UiDesignJson"
        const val INTERACTION = "Interaction"

        val SERIALIZABLE = ClassName(SERIALIZATION, SERIALIZABLE_CLASS)
        val SERIAL_NAME = ClassName(SERIALIZATION, SERIAL_NAME_CLASS)
        val JSON = ClassName(JSON_PACKAGE, JSON_CLASS)
        val SERIALIZER = MemberName(SERIALIZATION, SERIALIZER_FUNCTION)
        val COMPOSABLE = ClassName(COMPOSE_RUNTIME_PACKAGE, COMPOSABLE_CLASS)
        val MODIFIER = ClassName(COMPOSE_UI_PACKAGE, MODIFIER_CLASS)
        val BEHAVIOR_SPEC = ClassName(KOTEST_STYLE_PACKAGE, BEHAVIOR_SPEC_CLASS)

        fun toPascal(name: String): String = Name.toPascal(name)

        fun toCamel(name: String): String = name.replaceFirstChar { char -> char.lowercaseChar() }

        // Имя формата — константа перечисления или часть имени константы: `notReleased` → `NOT_RELEASED`.
        fun toConstant(name: String): String = name.replace(WORD_START, WORD_FORMAT)
            .uppercase()

        // Булево поле — с `is` (KT-NAME-7): `enabled` → `isEnabled`; ключ JSON — имя из контракта.
        fun toFieldName(name: String, kind: String?): String = if (kind == Constructs.BOOLEAN) {
            "$BOOLEAN_PREFIX${toPascal(name)}"
        } else {
            name
        }
    }

    private val runtimePackage = "$basePackage.$RUNTIME"
    private val jsonPackage = "$runtimePackage.$JSON_RUNTIME"
    private val documentationPackage = "$runtimePackage.$DOCUMENTATION_RUNTIME"

    fun getPackage(name: Name): String {
        val directoryPackage = name.directory
            .lowercase()
            .replace(oldChar = '/', newChar = '.')
        return "$basePackage.$directoryPackage"
    }

    fun getClassName(name: Name): ClassName = ClassName(getPackage(name), name.simple)

    fun getRuntimeClass(simple: String): ClassName = ClassName(runtimePackage, simple)

    fun getJsonClass(simple: String): ClassName = ClassName(jsonPackage, simple)

    fun getDocumentationClass(simple: String): ClassName = ClassName(documentationPackage, simple)

    // `Appearance` и вариант `plain` — `AppearancePlainSerializer`: сериализатор поля, суженного до варианта.
    fun getSerializerName(name: Name, variant: String? = null): ClassName {
        val suffix = variant?.let { value -> toPascal(value) }
            .orEmpty()
        val simple = "${name.simple}$suffix$SERIALIZER_SUFFIX"
        return ClassName(getPackage(name), simple)
    }

    // Имя типа в ошибках разбора — путь контракта: `core/component/Component`.
    fun getSerialName(name: Name): String = "${name.directory}/${name.simple}"

    fun getRootClass(simple: String): ClassName = ClassName(basePackage, simple)

    // Интерфейс отрисовки базовой модели: `Component` → `ComponentRenderers` в пакете `Component`.
    fun getRenderersClass(name: Name): ClassName = ClassName(getPackage(name), "${name.simple}$RENDERERS_SUFFIX")

    // Общие аргументы функций отрисовки: `Component` → `ComponentRenderContext` в пакете `Component`.
    fun getRenderContextClass(name: Name): ClassName = ClassName(getPackage(name), "${name.simple}$CONTEXT_SUFFIX")

    // Мост спеки `Render` к моку: `Component` → `ComponentRenderCalls` в пакете `Component`.
    fun getCallsClass(name: Name): ClassName = ClassName(getPackage(name), "${name.simple}$CALLS_SUFFIX")

    // Реализация интерфейса отрисовки, которая передаёт вызовы в мост: `ComponentRenderersBridge`.
    fun getBridgeClass(name: Name): ClassName = ClassName(getPackage(name), "${name.simple}$BRIDGE_SUFFIX")

    // Спека `Render` базовой модели: `ComponentRenderersSpec`.
    fun getRenderersSpecClass(name: Name): ClassName = ClassName(getPackage(name), "${name.simple}$SPEC_SUFFIX")

    // `component<T>()` у базовой модели `Component`.
    fun getBaseFunction(name: Name): MemberName = MemberName(getPackage(name), toCamel(name.simple))

    // `colorRoles(…)` у роли `ColorRole`, `icons(…)` у `Icon`.
    fun getRolesFunction(name: Name): MemberName {
        val simple = "${toCamel(name.simple)}$PLURAL"
        return MemberName(getPackage(name), simple)
    }
}
