package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration

// Открытый `oneOf` → `interface` с общими полями и рядом — интерфейс на вариант (format.md, «Композиция типов»,
// правило 8): классы вариантов задают наборы компонентов и продукта, поэтому своего сериализатора нет.
internal class OpenEmitter(
    private val names: KotlinNames,
    private val fields: FieldCode,
    private val documentation: DocumentationAnnotations,
) {

    fun getType(declaration: Declaration.OpenType): TypeSpec {
        val builder = TypeSpec.interfaceBuilder(names.getClassName(declaration.name))
        declaration.fields.forEach { field -> builder.addProperty(fields.getProperty(field, isAbstract = true)) }
        return builder.build()
    }

    fun getVariants(declaration: Declaration.OpenType): List<TypeSpec> {
        val open = declaration.name
        return declaration.variants
            .map { variant ->
                TypeSpec.interfaceBuilder(names.getClassName(open.getVariantTypeName(variant.name)))
                    .addAnnotations(documentation.getAnnotations(variant.documentation))
                    .addSuperinterface(names.getClassName(open))
                    .build()
            }
    }
}
