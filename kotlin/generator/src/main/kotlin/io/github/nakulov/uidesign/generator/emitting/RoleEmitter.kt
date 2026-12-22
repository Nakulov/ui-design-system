package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.reading.Constructs

private const val CUSTOM_CLASS = "Custom"
private const val ROLE = "Role"

// `role` → `interface : Role` с `value` (format.md, «Типы в коде»), `custom` — `data class Custom`; в JSON роль —
// её имя, разбор — по ролям продукта из `UiDesignJson`.
internal class RoleEmitter(
    private val names: KotlinNames,
    private val types: TypeNames,
    private val annotations: SerialAnnotations,
) {

    fun getType(declaration: Declaration.RoleType): TypeSpec {
        val role = names.getClassName(declaration.name)
        val valueType = types.getTypeName(declaration.valueType)
        val builder = TypeSpec.interfaceBuilder(role)
            .addAnnotation(annotations.getSerializableWith(declaration.name))
            .addSuperinterface(names.getRuntimeClass(ROLE))
            .addProperty(
                PropertySpec.builder(Constructs.VALUE, valueType)
                    .build(),
            )
        if (declaration.isCustom) {
            builder.addType(makeCustom(role, valueType))
        }
        return builder.build()
    }

    private fun makeCustom(role: ClassName, valueType: TypeName): TypeSpec {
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
        return TypeSpec.classBuilder(CUSTOM_CLASS)
            .addModifiers(KModifier.DATA)
            .primaryConstructor(constructor)
            .addProperty(value)
            .addProperty(name)
            .addSuperinterface(role)
            .build()
    }
}
