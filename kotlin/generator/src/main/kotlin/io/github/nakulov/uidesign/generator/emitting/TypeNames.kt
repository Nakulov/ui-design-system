package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.BOOLEAN
import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FLOAT
import com.squareup.kotlinpoet.INT
import com.squareup.kotlinpoet.LIST
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.SET
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeName
import com.squareup.kotlinpoet.TypeVariableName
import com.squareup.kotlinpoet.WildcardTypeName
import io.github.nakulov.uidesign.generator.linking.Field
import io.github.nakulov.uidesign.generator.linking.TypeUse
import io.github.nakulov.uidesign.generator.reading.Constructs

private const val PAYLOAD = "Payload"

// Типы — по docs/project/contracts/format.md, «Примитивные типы», «Массивы».
internal class TypeNames(
    private val names: KotlinNames,
) {

    fun getTypeName(type: TypeUse): TypeName = when (type) {
        is TypeUse.Primitive -> getPrimitive(type.kind)
        is TypeUse.Declared -> getDeclared(type)
        is TypeUse.Items -> getCollection(type).parameterizedBy(getTypeName(type.item))
        TypeUse.Parameter -> TypeVariableName(KotlinNames.PARAMETER)
    }

    fun getFieldType(field: Field): TypeName = getTypeName(field.type).copy(nullable = !field.isRequired)

    fun getClassName(type: TypeUse.Declared): ClassName {
        val owner = names.getClassName(type.name)
        val variant = type.variant
        return if (variant == null) {
            owner
        } else {
            owner.nestedClass(KotlinNames.toPascal(variant))
        }
    }

    private fun getDeclared(type: TypeUse.Declared): TypeName {
        val bound = type.bound
        val className = getClassName(type)
        return if (bound == null) {
            className
        } else {
            className.parameterizedBy(WildcardTypeName.producerOf(names.getClassName(bound)))
        }
    }

    private fun getCollection(items: TypeUse.Items): ClassName = if (items.isUnique) {
        SET
    } else {
        LIST
    }

    private fun getPrimitive(kind: String): TypeName = when (kind) {
        Constructs.STRING -> STRING
        Constructs.BOOLEAN -> BOOLEAN
        Constructs.INTEGER -> INT
        Constructs.FLOAT -> FLOAT
        Constructs.COLOR -> names.getRuntimeClass(KotlinNames.COLOR_VALUE)
        else -> names.getRuntimeClass(PAYLOAD)
    }
}
