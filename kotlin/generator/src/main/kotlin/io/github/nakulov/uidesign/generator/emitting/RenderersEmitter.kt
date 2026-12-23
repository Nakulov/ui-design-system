package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.UNIT
import io.github.nakulov.uidesign.generator.linking.Declaration

private const val WHEN_FORMAT = "when·(%N)·{\n⇥"
private const val BRANCH_FORMAT = "is·%T·->·%N(\n⇥%N,\n%N,\n%N,\n⇤)\n"
private const val ELSE_FORMAT = "else·->·%N(\n⇥%N,\n%N,\n%N,\n⇤)\n"
private const val END_FORMAT = "⇤}\n"

// Интерфейс отрисовки базовой модели (docs/project/contracts/format.md, «Типы в коде»): `@Composable`-функция на
// реализацию и `Other` для реализаций продукта. Значений по умолчанию у параметров нет: забытый `modifier` или
// обработчик не компилируется. `Render` — расширение, а не метод интерфейса: выбор нельзя переопределить и потерять
// компонент.
internal class RenderersEmitter(
    private val names: KotlinNames,
) {

    companion object {

        const val OTHER = "Other"
        const val RENDER = "Render"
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

    fun getRender(base: Declaration.BaseType, implementations: List<Declaration.ObjectType>): FunSpec {
        val component = getComponentParameter(base)
        val code = CodeBlock.builder()
            .add(WHEN_FORMAT, component)
        implementations.forEach { implementation ->
            code.add(
                BRANCH_FORMAT,
                names.getClassName(implementation.name),
                implementation.name
                    .simple,
                component,
                MODIFIER_PARAMETER,
                CONSUMER_PARAMETER,
            )
        }
        code.add(
            ELSE_FORMAT,
            OTHER,
            component,
            MODIFIER_PARAMETER,
            CONSUMER_PARAMETER,
        )
            .add(END_FORMAT)
        return FunSpec.builder(RENDER)
            .addAnnotation(KotlinNames.COMPOSABLE)
            .receiver(names.getRenderersClass(base.name))
            .addParameters(getParameters(base, names.getClassName(base.name)))
            .addCode(code.build())
            .build()
    }

    // Модель, `modifier` от родителя (`weight` из `RowScope`) и обработчик взаимодействий — в этом порядке.
    fun getParameters(base: Declaration.BaseType, type: ClassName): List<ParameterSpec> = listOf(
        ParameterSpec.builder(getComponentParameter(base), type)
            .build(),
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
