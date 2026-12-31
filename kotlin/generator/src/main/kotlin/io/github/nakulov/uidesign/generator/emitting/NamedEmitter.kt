package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Field
import io.github.nakulov.uidesign.generator.linking.TypeUse
import io.github.nakulov.uidesign.generator.reading.Constructs

// Именованный тип → `@JvmInline value class` с границами (format.md, «Типы в коде»).
internal class NamedEmitter(
    private val fields: FieldCode,
    private val requires: RequireCode,
    private val annotations: SerialAnnotations,
) {

    fun getType(declaration: Declaration.NamedType): TypeSpec {
        val value = getFields(declaration)
        return fields.makeWithFields(
            builder = TypeSpec.classBuilder(declaration.name.simple),
            fields = value,
            requires = requires.getCode(value),
        )
            .addModifiers(KModifier.VALUE)
            .addAnnotation(JvmInline::class)
            .addAnnotation(annotations.getSerializable())
            .build()
    }

    // Поле одно — `value`; границы типа — его границы.
    fun getFields(declaration: Declaration.NamedType): List<Field> = listOf(
        Field(
            name = Constructs.VALUE,
            type = TypeUse.Primitive(kind = declaration.kind),
            isRequired = true,
            bounds = declaration.bounds,
        ),
    )
}
