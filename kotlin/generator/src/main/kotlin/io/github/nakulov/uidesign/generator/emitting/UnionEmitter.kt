package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.linking.TypeUse
import io.github.nakulov.uidesign.generator.linking.Variant
import io.github.nakulov.uidesign.generator.reading.Constructs

// `oneOf` → `sealed interface` с вложенными вариантами (format.md, «Типы в коде»); шкала с величинами — общее поле
// `value` (правило 7 «Композиции типов»); набор открытого `oneOf` — его `sealed`-наследник (правило 8).
internal class UnionEmitter(
    private val names: KotlinNames,
    private val types: TypeNames,
    private val values: ValueCode,
    private val fields: FieldCode,
    private val requires: RequireCode,
    private val annotations: SerialAnnotations,
    private val documentation: DocumentationAnnotations,
) {

    fun getType(declaration: Declaration.UnionType): TypeSpec {
        val union = names.getClassName(declaration.name)
        val parent = declaration.parent
        val shared = declaration.shared
        val builder = TypeSpec.interfaceBuilder(union)
            .addModifiers(KModifier.SEALED)
            .addAnnotation(annotations.getSerializableWith(declaration.name))
        parent?.let { name -> builder.addSuperinterface(names.getClassName(name)) }
        shared?.let { type ->
            val property = PropertySpec.builder(Constructs.VALUE, types.getTypeName(type))
                .build()
            builder.addProperty(property)
        }
        declaration.variants.forEach { variant ->
            builder.addType(
                getVariant(
                    union = union,
                    parent = parent,
                    variant = variant,
                    shared = shared,
                ),
            )
        }
        return builder.build()
    }

    // Вариант набора открытого `oneOf` реализует и интерфейс варианта (`TextEvent.Click : TextEvent, EventClick`).
    private fun getVariant(
        union: ClassName,
        parent: Name?,
        variant: Variant,
        shared: TypeUse?,
    ): TypeSpec {
        val simple = KotlinNames.toPascal(variant.name)
        val data = (variant as? Variant.Data)?.fields.orEmpty()
        val builder = if (data.isEmpty()) {
            TypeSpec.objectBuilder(simple)
        } else {
            fields.makeWithFields(
                builder = TypeSpec.classBuilder(simple),
                fields = data,
                requires = requires.getCode(data, variant.name),
            )
        }
        builder.addAnnotations(documentation.getAnnotations(variant.documentation))
        // Вариант-объект пишет сериализатор класса; у варианта-значения класс — только контейнер `value`.
        if (variant is Variant.Data && !variant.isValue) {
            builder.addAnnotation(annotations.getSerializable())
        }
        val value = (variant as? Variant.Empty)?.value
        if (value != null && shared != null) {
            val property = PropertySpec
                .builder(
                    Constructs.VALUE,
                    types.getTypeName(shared),
                    KModifier.OVERRIDE,
                )
                .initializer(values.getCode(value))
                .build()
            builder.addProperty(property)
        }
        builder.addModifiers(KModifier.DATA)
            .addSuperinterface(union)
        parent?.let { name -> builder.addSuperinterface(names.getClassName(name.getVariantTypeName(variant.name))) }
        return builder.build()
    }
}
