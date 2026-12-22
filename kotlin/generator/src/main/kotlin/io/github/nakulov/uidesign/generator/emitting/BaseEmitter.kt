package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration

// `base` → `interface` с полями без значений: реализации — и библиотека, и продукт.
internal class BaseEmitter(
    private val fields: FieldCode,
) {

    fun getType(declaration: Declaration.BaseType): TypeSpec {
        val builder = TypeSpec.interfaceBuilder(declaration.name.simple)
        declaration.fields.forEach { field -> builder.addProperty(fields.getProperty(field, isAbstract = true)) }
        return builder.build()
    }
}
