package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Variant

// Взаимодействие → `sealed interface <Реализация>Interaction : Interaction` с вариантом на событие набора
// (format.md, «Типы в коде»): в JSON не записывается — без сериализатора и `@SerialName`.
internal class InteractionEmitter(
    private val names: KotlinNames,
    private val types: TypeNames,
    private val fields: FieldCode,
) {

    fun getType(declaration: Declaration.InteractionType): TypeSpec {
        val interaction = names.getClassName(declaration.name)
        val builder = TypeSpec.interfaceBuilder(interaction)
            .addModifiers(KModifier.SEALED)
            .addSuperinterface(names.getRuntimeClass(KotlinNames.INTERACTION))
        declaration.variants.forEach { variant -> builder.addType(getVariant(interaction, variant)) }
        return builder.build()
    }

    private fun getVariant(interaction: ClassName, variant: Variant.Data): TypeSpec {
        val constructor = FunSpec.constructorBuilder()
        val builder = TypeSpec.classBuilder(KotlinNames.toPascal(variant.name))
            .addModifiers(KModifier.DATA)
            .addSuperinterface(interaction)
        variant.fields.forEach { field ->
            constructor.addParameter(fields.getParameter(field))
            val name = fields.getName(field)
            val property = PropertySpec.builder(name, types.getFieldType(field))
                .initializer(KotlinNames.NAME_FORMAT, name)
            if (field.isOverride) {
                property.addModifiers(KModifier.OVERRIDE)
            }
            builder.addProperty(property.build())
        }
        return builder.primaryConstructor(constructor.build())
            .build()
    }
}
