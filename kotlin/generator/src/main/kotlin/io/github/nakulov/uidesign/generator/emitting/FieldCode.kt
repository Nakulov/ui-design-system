package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Field
import io.github.nakulov.uidesign.generator.linking.TypeUse

private const val NULL_FORMAT = "null"

// Поле в коде (format.md, «Свойства»): необязательное — `T? = null`, `default` и `defaultsTo` — значение; ключ JSON —
// `@SerialName`, поле, суженное до варианта, — сериализатор варианта.
internal class FieldCode(
    private val types: TypeNames,
    private val values: ValueCode,
    private val annotations: SerialAnnotations,
    private val documentation: DocumentationAnnotations,
) {

    // Имя поля в коде; в JSON — `field.name`.
    fun getName(field: Field): String = getName(field.name, field.type)

    fun getParameter(field: Field): ParameterSpec {
        val builder = ParameterSpec.builder(getName(field), types.getFieldType(field))
        getDefault(field)?.let { code -> builder.defaultValue(code) }
        return builder.build()
    }

    fun getProperty(field: Field, isAbstract: Boolean = false): PropertySpec {
        val builder = PropertySpec.builder(getName(field), types.getFieldType(field))
            .addAnnotations(documentation.getAnnotations(field.documentation))
        if (field.isOverride) {
            builder.addModifiers(KModifier.OVERRIDE)
        }
        val type = field.type
        if (!isAbstract) {
            builder.initializer(KotlinNames.NAME_FORMAT, getName(field))
                .addAnnotation(annotations.getSerialName(field.name))
            if (type is TypeUse.Items && type.isUnique) {
                builder.addAnnotation(annotations.getUniqueVariants())
            }
        }
        if (field.isNarrowed && type is TypeUse.Declared) {
            builder.addAnnotation(annotations.getSerializableWith(type.name, type.variant))
        }
        return builder.build()
    }

    // Необязательные поля — в конце (KT-CLASS-7), внутри групп — порядок контракта: `sortedBy` его сохраняет.
    // Границы — в теле первичного конструктора (`init`): объект с нарушением не создаётся.
    fun makeWithFields(
        builder: TypeSpec.Builder,
        fields: List<Field>,
        requires: CodeBlock,
    ): TypeSpec.Builder {
        val constructor = FunSpec.constructorBuilder()
            .addCode(requires)
        fields.sortedBy { field -> !field.isRequired }
            .forEach { field ->
                constructor.addParameter(getParameter(field))
                builder.addProperty(getProperty(field))
            }
        return builder.primaryConstructor(constructor.build())
    }

    private fun getName(name: String, type: TypeUse): String =
        KotlinNames.toFieldName(name, (type as? TypeUse.Primitive)?.kind)

    private fun getDefault(field: Field): CodeBlock? {
        val default = field.default
        val defaultsTo = field.defaultsTo
        return when {
            default != null -> values.getCode(default)
            defaultsTo != null -> CodeBlock.of(KotlinNames.NAME_FORMAT, getName(defaultsTo, field.type))
            !field.isRequired -> CodeBlock.of(NULL_FORMAT)
            else -> null
        }
    }
}
