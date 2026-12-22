package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration

// `base` → `interface` с полями без значений: реализации — и библиотека, и продукт; в JSON — `<Base>Serializer`.
internal class BaseEmitter(
    private val fields: FieldCode,
    private val annotations: SerialAnnotations,
) {

    fun getType(declaration: Declaration.BaseType): TypeSpec {
        val builder = TypeSpec.interfaceBuilder(declaration.name.simple)
            .addAnnotation(annotations.getSerializableWith(declaration.name))
        declaration.fields.forEach { field -> builder.addProperty(fields.getProperty(field, isAbstract = true)) }
        return builder.build()
    }
}
