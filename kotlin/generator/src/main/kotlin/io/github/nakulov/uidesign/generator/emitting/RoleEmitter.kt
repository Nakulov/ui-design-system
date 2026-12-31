package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.reading.Constructs

private const val ROLE = "Role"

// `role` → `interface : Role` с `value` (format.md, «Типы в коде»), `custom` — рядом `data class <Роль>Custom`; в JSON
// роль — её имя, разбор — по ролям продукта из `UiDesignJson`.
internal class RoleEmitter(
    private val names: KotlinNames,
    private val types: TypeNames,
    private val annotations: SerialAnnotations,
) {

    fun getType(declaration: Declaration.RoleType): TypeSpec {
        val value = PropertySpec.builder(Constructs.VALUE, types.getTypeName(declaration.valueType))
            .build()
        return TypeSpec.interfaceBuilder(names.getClassName(declaration.name))
            .addAnnotation(annotations.getSerializableWith(declaration.name))
            .addSuperinterface(names.getRuntimeClass(ROLE))
            .addProperty(value)
            .build()
    }

    fun findCustom(declaration: Declaration.RoleType): TypeSpec? {
        if (!declaration.isCustom) return null
        val valueType = types.getTypeName(declaration.valueType)
        val constructor = FunSpec.constructorBuilder()
            .addParameter(Constructs.VALUE, valueType)
            .build()
        val value = PropertySpec
            .builder(
                Constructs.VALUE,
                valueType,
                KModifier.OVERRIDE,
            )
            .initializer(KotlinNames.NAME_FORMAT, Constructs.VALUE)
            .build()
        val name = PropertySpec
            .builder(
                Constructs.NAME,
                STRING,
                KModifier.OVERRIDE,
            )
            .initializer(KotlinNames.STRING_FORMAT, Constructs.CUSTOM)
            .build()
        val customName = declaration.name
            .getVariantTypeName(Constructs.CUSTOM)
        return TypeSpec.classBuilder(names.getClassName(customName))
            .addModifiers(KModifier.DATA)
            .primaryConstructor(constructor)
            .addProperty(value)
            .addProperty(name)
            .addSuperinterface(names.getClassName(declaration.name))
            .build()
    }
}
