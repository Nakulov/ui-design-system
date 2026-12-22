package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.TypeVariableName
import io.github.nakulov.uidesign.generator.linking.Declaration

// `object` → `@Serializable data class`; без полей — `data object`; обобщённый — `<T : Base>`; реализация — `: Base`
// и `@SerialName` с именем реализации: ключ обёртки в JSON (format.md, «Запись значений»).
internal class ObjectEmitter(
    private val names: KotlinNames,
    private val fields: FieldCode,
    private val requires: RequireCode,
    private val annotations: SerialAnnotations,
) {

    fun getType(declaration: Declaration.ObjectType): TypeSpec {
        val simple = declaration.name.simple
        val builder = if (declaration.fields.isEmpty()) {
            TypeSpec.objectBuilder(simple)
        } else {
            fields.makeWithFields(
                builder = TypeSpec.classBuilder(simple),
                fields = declaration.fields,
                requires = requires.getCode(declaration.fields),
            )
        }
        builder.addAnnotation(annotations.getSerializable())
        declaration.bound?.let { bound ->
            builder.addTypeVariable(TypeVariableName(KotlinNames.PARAMETER, names.getClassName(bound)))
        }
        declaration.parent?.let { parent ->
            builder.addAnnotation(annotations.getSerialName(simple))
                .addSuperinterface(names.getClassName(parent))
        }
        return builder.addModifiers(KModifier.DATA)
            .build()
    }
}
