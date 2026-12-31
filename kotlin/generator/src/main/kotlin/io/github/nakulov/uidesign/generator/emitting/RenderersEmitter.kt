package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.UNIT
import io.github.nakulov.uidesign.generator.linking.Declaration

// Интерфейс отрисовки базовой модели (docs/project/contracts/format.md, «Типы в коде»): `@Composable`-функция на
// реализацию и `Other` для реализаций продукта. Значений по умолчанию у параметров нет: забытый `modifier` или
// обработчик не компилируется.
internal class RenderersEmitter(
    private val names: KotlinNames,
) {

    companion object {

        const val OTHER = "Other"
        const val MODIFIER_PARAMETER = "modifier"
        const val CONSUMER_PARAMETER = "interactionConsumer"
    }

    val consumerType: LambdaTypeName = LambdaTypeName.get(
        parameters = listOf(ParameterSpec.unnamed(names.getRuntimeClass(KotlinNames.INTERACTION))),
        returnType = UNIT,
    )

    fun getInterface(base: Declaration.BaseType, implementations: List<Declaration.ObjectType>): TypeSpec {
        val builder = TypeSpec.interfaceBuilder(names.getRenderersClass(base.name))
        implementations.forEach { implementation ->
            val simple = implementation.name
                .simple
            val function = getFunction(
                base,
                simple,
                names.getClassName(implementation.name),
            )
            builder.addFunction(function)
        }
        val other = getFunction(
            base,
            OTHER,
            names.getClassName(base.name),
        )
        return builder.addFunction(other)
            .build()
    }

    // Модель, `modifier` от родителя (`weight` из `RowScope`) и обработчик взаимодействий — в этом порядке.
    fun getParameters(base: Declaration.BaseType, type: ClassName): List<ParameterSpec> {
        val component = ParameterSpec.builder(getComponentParameter(base), type)
            .build()
        return listOf(component) + getContextParameters()
    }

    // Параметры, одинаковые у функций всех реализаций.
    fun getContextParameters(): List<ParameterSpec> = listOf(
        ParameterSpec.builder(MODIFIER_PARAMETER, KotlinNames.MODIFIER)
            .build(),
        ParameterSpec.builder(CONSUMER_PARAMETER, consumerType)
            .build(),
    )

    // Параметр модели — имя базовой модели с маленькой буквы: `component`.
    fun getComponentParameter(base: Declaration.BaseType): String = KotlinNames.toCamel(
        base.name
            .simple,
    )

    private fun getFunction(
        base: Declaration.BaseType,
        simple: String,
        type: ClassName,
    ): FunSpec = FunSpec.builder(simple)
        .addModifiers(KModifier.ABSTRACT)
        .addAnnotation(KotlinNames.COMPOSABLE)
        .addParameters(getParameters(base, type))
        .build()
}
