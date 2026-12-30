package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.linking.TypeUse
import io.github.nakulov.uidesign.generator.linking.Variant

private const val ONE_OF_SERIALIZER = "OneOfSerializer"
private const val ONE_OF_VARIANT = "OneOfVariant"
private const val BASE_SERIALIZER = "BaseSerializer"
private const val ROLE_SERIALIZER = "RoleSerializer"
private const val BASE_CLASS = "baseClass"
private const val ROLE_CLASS = "roleClass"
private const val ONE_OF_FORMAT = "\n⇥serialName·=·%S,\nvariants·=·listOf(\n⇥%L⇤),\n⇤"
private const val NO_VARIANTS_FORMAT = "\n⇥serialName·=·%S,\nvariants·=·emptyList(),\n⇤"
private const val REGISTERED_FORMAT = "\n⇥serialName·=·%S,\n%N·=·%T::class,\n⇤"
private const val ITEM_FORMAT = "%L,\n"
private const val EMPTY_FORMAT = "%T.Empty(name·=·%S,·value·=·%T)"
private const val DATA_FORMAT = "%T.Data(\n⇥name·=·%S,\ntype·=·%T::class,\nserializer·=·%M<%T>(),\n⇤)"
private const val VALUE_FORMAT = "%T.Value(\n⇥name·=·%S,\ntype·=·%T::class,\nserializer·=·%M<%T>(),\n" +
    "variantFunction·=·{·value·->·%T(%L·=·value)·},\nvalueFunction·=·{·variant·->·variant.%L·},\n⇤)"

// Свои сериализаторы формата (docs/project/contracts/format.md, «Запись значений») — наследники рукописных
// `OneOfSerializer`, `BaseSerializer`, `RoleSerializer` из `runtime.json`: объект на тип и на сужение поля до варианта.
// Параметры суперкласса — один блок: KotlinPoet печатает его как есть, переносы задают форматы.
internal class SerializerEmitter(
    private val names: KotlinNames,
    private val types: TypeNames,
    private val fields: FieldCode,
) {

    fun getUnion(declaration: Declaration.UnionType): TypeSpec = getOneOf(
        serializer = names.getSerializerName(declaration.name),
        union = declaration.name,
        type = names.getClassName(declaration.name),
        variants = declaration.variants,
    )

    // Сужение `Appearance` до `plain`: запись та же — `{ "plain": {} }`, другой вариант — ошибка разбора.
    fun getNarrowed(declaration: Declaration.UnionType, variant: Variant): TypeSpec = getOneOf(
        serializer = names.getSerializerName(declaration.name, variant.name),
        union = declaration.name,
        type = types.getClassName(TypeUse.Declared(name = declaration.name, variant = variant.name)),
        variants = listOf(variant),
    )

    fun getBase(declaration: Declaration.BaseType): TypeSpec = getRegistered(
        superclass = BASE_SERIALIZER,
        classParameter = BASE_CLASS,
        name = declaration.name,
    )

    fun getRole(declaration: Declaration.RoleType): TypeSpec = getRegistered(
        superclass = ROLE_SERIALIZER,
        classParameter = ROLE_CLASS,
        name = declaration.name,
    )

    private fun getOneOf(
        serializer: ClassName,
        union: Name,
        type: ClassName,
        variants: List<Variant>,
    ): TypeSpec {
        val items = CodeBlock.builder()
        variants.forEach { variant -> items.add(ITEM_FORMAT, getVariant(union, variant)) }
        // Набор без вариантов (`BadgeEvent`) — `emptyList()`: пустой `listOf(\n)` KotlinPoet печатает в две строки.
        val parameters = if (variants.isEmpty()) {
            CodeBlock.of(NO_VARIANTS_FORMAT, names.getSerialName(union))
        } else {
            CodeBlock.of(
                ONE_OF_FORMAT,
                names.getSerialName(union),
                items.build(),
            )
        }
        return TypeSpec.objectBuilder(serializer)
            .superclass(
                names.getJsonClass(ONE_OF_SERIALIZER)
                    .parameterizedBy(type),
            )
            .addSuperclassConstructorParameter(parameters)
            .build()
    }

    private fun getRegistered(
        superclass: String,
        classParameter: String,
        name: Name,
    ): TypeSpec {
        val type = names.getClassName(name)
        return TypeSpec.objectBuilder(names.getSerializerName(name))
            .superclass(
                names.getJsonClass(superclass)
                    .parameterizedBy(type),
            )
            .addSuperclassConstructorParameter(
                REGISTERED_FORMAT,
                names.getSerialName(name),
                classParameter,
                type,
            )
            .build()
    }

    private fun getVariant(union: Name, variant: Variant): CodeBlock {
        val oneOfVariant = names.getJsonClass(ONE_OF_VARIANT)
        val type = types.getClassName(TypeUse.Declared(name = union, variant = variant.name))
        return when (variant) {
            is Variant.Empty -> CodeBlock.of(
                EMPTY_FORMAT,
                oneOfVariant,
                variant.name,
                type,
            )

            is Variant.Data -> if (variant.isValue) {
                getValue(
                    oneOfVariant,
                    type,
                    variant,
                )
            } else {
                CodeBlock.of(
                    DATA_FORMAT,
                    oneOfVariant,
                    variant.name,
                    type,
                    KotlinNames.SERIALIZER,
                    type,
                )
            }
        }
    }

    // Имя поля — то же, что в классе варианта: у `boolean` это `isValue`.
    private fun getValue(
        oneOfVariant: ClassName,
        type: ClassName,
        variant: Variant.Data,
    ): CodeBlock {
        val field = variant.fields
            .single()
        val name = fields.getName(field)
        return CodeBlock.of(
            VALUE_FORMAT,
            oneOfVariant,
            variant.name,
            type,
            KotlinNames.SERIALIZER,
            types.getTypeName(field.type),
            type,
            name,
            name,
        )
    }
}
