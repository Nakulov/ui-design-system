package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Variant
import io.github.nakulov.uidesign.generator.reading.Constructs

// `enum` → `@Serializable enum class`, в JSON — имя значения; с `valueType` — величина в поле `value` каждого значения.
internal class EnumEmitter(
    private val types: TypeNames,
    private val values: ValueCode,
    private val annotations: SerialAnnotations,
    private val documentation: DocumentationAnnotations,
) {

    fun getType(declaration: Declaration.EnumType): TypeSpec {
        val builder = TypeSpec.enumBuilder(declaration.name.simple)
            .addAnnotation(annotations.getSerializable())
        declaration.valueType?.let { valueType ->
            val type = types.getTypeName(valueType)
            val constructor = FunSpec.constructorBuilder()
                .addParameter(Constructs.VALUE, type)
                .build()
            val property = PropertySpec.builder(Constructs.VALUE, type)
                .initializer(KotlinNames.NAME_FORMAT, Constructs.VALUE)
                .build()
            builder.primaryConstructor(constructor)
                .addProperty(property)
        }
        declaration.entries.forEach { entry ->
            builder.addEnumConstant(KotlinNames.toPascal(entry.name), makeConstant(entry))
        }
        return builder.build()
    }

    private fun makeConstant(entry: Variant.Empty): TypeSpec {
        val constant = TypeSpec.anonymousClassBuilder()
            .addAnnotations(documentation.getAnnotations(entry.documentation))
            .addAnnotation(annotations.getSerialName(entry.name))
        entry.value?.let { value ->
            constant.addSuperclassConstructorParameter(
                KotlinNames.ARGUMENT_FORMAT,
                Constructs.VALUE,
                values.getCode(value),
            )
        }
        return constant.build()
    }
}
