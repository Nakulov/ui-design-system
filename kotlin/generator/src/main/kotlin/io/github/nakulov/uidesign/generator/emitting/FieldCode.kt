package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Field

private const val NULL_FORMAT = "null"

// Поле в коде (format.md, «Свойства»): необязательное — `T? = null`, `default` и `defaultsTo` — значение.
internal class FieldCode(
    private val types: TypeNames,
    private val values: ValueCode,
) {

    fun getParameter(field: Field): ParameterSpec {
        val builder = ParameterSpec.builder(field.name, types.getFieldType(field))
        getDefault(field)?.let { code -> builder.defaultValue(code) }
        return builder.build()
    }

    fun getProperty(field: Field, isAbstract: Boolean = false): PropertySpec {
        val builder = PropertySpec.builder(field.name, types.getFieldType(field))
        if (field.isOverride) {
            builder.addModifiers(KModifier.OVERRIDE)
        }
        if (!isAbstract) {
            builder.initializer(KotlinNames.NAME_FORMAT, field.name)
        }
        return builder.build()
    }

    // Границы — в теле первичного конструктора (`init`): объект с нарушением не создаётся.
    fun makeWithFields(
        builder: TypeSpec.Builder,
        fields: List<Field>,
        requires: CodeBlock,
    ): TypeSpec.Builder {
        val constructor = FunSpec.constructorBuilder()
            .addCode(requires)
        fields.forEach { field ->
            constructor.addParameter(getParameter(field))
            builder.addProperty(getProperty(field))
        }
        return builder.primaryConstructor(constructor.build())
    }

    private fun getDefault(field: Field): CodeBlock? {
        val default = field.default
        val defaultsTo = field.defaultsTo
        return when {
            default != null -> values.getCode(default)
            defaultsTo != null -> CodeBlock.of(KotlinNames.NAME_FORMAT, defaultsTo)
            !field.isRequired -> CodeBlock.of(NULL_FORMAT)
            else -> null
        }
    }
}
