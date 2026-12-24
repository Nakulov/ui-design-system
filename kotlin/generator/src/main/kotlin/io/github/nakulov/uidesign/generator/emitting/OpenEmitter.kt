package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration

// Открытый `oneOf` → `interface` с общими полями и вложенным интерфейсом на вариант (format.md, «Композиция типов»,
// правило 8): классы вариантов задают наборы компонентов и продукта, поэтому своего сериализатора нет.
internal class OpenEmitter(
    private val names: KotlinNames,
    private val fields: FieldCode,
    private val documentation: DocumentationAnnotations,
) {

    fun getType(declaration: Declaration.OpenType): TypeSpec {
        val open = names.getClassName(declaration.name)
        val builder = TypeSpec.interfaceBuilder(open)
        declaration.fields.forEach { field -> builder.addProperty(fields.getProperty(field, isAbstract = true)) }
        declaration.variants.forEach { variant ->
            val type = TypeSpec.interfaceBuilder(KotlinNames.toPascal(variant.name))
                .addAnnotations(documentation.getAnnotations(variant.documentation))
                .addSuperinterface(open)
                .build()
            builder.addType(type)
        }
        return builder.build()
    }
}
