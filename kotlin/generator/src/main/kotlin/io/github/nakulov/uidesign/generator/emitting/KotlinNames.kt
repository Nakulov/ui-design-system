package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import io.github.nakulov.uidesign.generator.linking.Name

// Пакет на сущность: `<база>.<слой>.<сущность в нижнем регистре>`, рукописные типы — в `<база>.runtime`.
internal class KotlinNames(
    private val basePackage: String,
) {

    companion object {

        const val RUNTIME = "runtime"
        const val COLOR_VALUE = "ColorValue"
        const val PAYLOAD = "Payload"
        const val PARAMETER = "T"
        const val CUSTOM_CLASS = "Custom"
        const val NAME_FORMAT = "%N"
        const val STRING_FORMAT = "%S"
        const val ARGUMENT_FORMAT = "%N·=·%L"

        fun toPascal(name: String): String = name.replaceFirstChar { char -> char.uppercaseChar() }
    }

    private val runtimePackage = "$basePackage.$RUNTIME"

    fun getPackage(name: Name): String = "$basePackage.${name.entity.lowercase().replace(oldChar = '/', newChar = '.')}"

    fun getClassName(name: Name): ClassName = ClassName(getPackage(name), name.simple)

    fun getRuntimeClass(simple: String): ClassName = ClassName(runtimePackage, simple)
}
