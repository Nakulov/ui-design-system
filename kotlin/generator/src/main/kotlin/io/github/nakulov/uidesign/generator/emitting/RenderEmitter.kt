package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration

private const val CONTEXT_PARAMETER = "context"
private const val CONTEXT_FORMAT = "val·%N·=·%T(%N·=·%N,·%N·=·%N)\n"
private const val WHEN_FORMAT = "when·(%N)·{\n⇥"
private const val BRANCH_FORMAT = "is·%T·->·%N(%N,·%N)\n"
private const val ELSE_FORMAT = "else·->·%N(%N,·%N)\n"
private const val END_FORMAT = "⇤}\n"
private const val CALL_FORMAT = "%N(\n⇥%N,\n%N.%N,\n%N.%N,\n⇤)\n"

// Выбор функции отрисовки по классу модели (docs/project/contracts/format.md, «Типы в коде»). `Render` — расширение,
// а не метод интерфейса: выбор нельзя переопределить и потерять компонент. На реализацию — ветка в одну строку и своя
// функция: `Render` не растёт на шесть строк с каждым компонентом (KT-FUN-7). Общие аргументы — в
// `<База>RenderContext`.
internal class RenderEmitter(
    private val names: KotlinNames,
    private val renderers: RenderersEmitter,
) {

    companion object {

        const val RENDER = "Render"
    }

    fun getContext(base: Declaration.BaseType): TypeSpec {
        val parameters = renderers.getContextParameters()
        val constructor = FunSpec.constructorBuilder()
            .addParameters(parameters)
            .build()
        val properties = parameters.map { parameter ->
            PropertySpec.builder(parameter.name, parameter.type)
                .initializer(KotlinNames.NAME_FORMAT, parameter.name)
                .build()
        }
        return TypeSpec.classBuilder(names.getRenderContextClass(base.name))
            .addModifiers(KModifier.INTERNAL, KModifier.DATA)
            .primaryConstructor(constructor)
            .addProperties(properties)
            .build()
    }

    // `Render` и функции реализаций, которые он вызывает, — в порядке веток.
    fun getFunctions(base: Declaration.BaseType, implementations: List<Declaration.ObjectType>): List<FunSpec> {
        val branches = implementations.map { implementation ->
            val name = implementation.name
            getBranch(
                base,
                name.simple,
                names.getClassName(name),
            )
        }
        val other = getBranch(
            base,
            RenderersEmitter.OTHER,
            names.getClassName(base.name),
        )
        return listOf(getRender(base, implementations)) + branches + other
    }

    private fun getRender(base: Declaration.BaseType, implementations: List<Declaration.ObjectType>): FunSpec {
        val component = renderers.getComponentParameter(base)
        val modifier = RenderersEmitter.MODIFIER_PARAMETER
        val consumer = RenderersEmitter.CONSUMER_PARAMETER
        val code = CodeBlock.builder()
            .add(
                CONTEXT_FORMAT,
                CONTEXT_PARAMETER,
                names.getRenderContextClass(base.name),
                modifier,
                modifier,
                consumer,
                consumer,
            )
            .add(WHEN_FORMAT, component)
        implementations.forEach { implementation ->
            val name = implementation.name
            code.add(
                BRANCH_FORMAT,
                names.getClassName(name),
                getBranchName(name.simple),
                component,
                CONTEXT_PARAMETER,
            )
        }
        code.add(
            ELSE_FORMAT,
            getBranchName(RenderersEmitter.OTHER),
            component,
            CONTEXT_PARAMETER,
        )
            .add(END_FORMAT)
        return FunSpec.builder(RENDER)
            .addAnnotation(KotlinNames.COMPOSABLE)
            .receiver(names.getRenderersClass(base.name))
            .addParameters(renderers.getParameters(base, names.getClassName(base.name)))
            .addCode(code.build())
            .build()
    }

    private fun getBranch(
        base: Declaration.BaseType,
        simple: String,
        type: ClassName,
    ): FunSpec {
        val component = renderers.getComponentParameter(base)
        return FunSpec.builder(getBranchName(simple))
            .addModifiers(KModifier.PRIVATE)
            .addAnnotation(KotlinNames.COMPOSABLE)
            .receiver(names.getRenderersClass(base.name))
            .addParameter(component, type)
            .addParameter(CONTEXT_PARAMETER, names.getRenderContextClass(base.name))
            .addCode(
                CALL_FORMAT,
                simple,
                component,
                CONTEXT_PARAMETER,
                RenderersEmitter.MODIFIER_PARAMETER,
                CONTEXT_PARAMETER,
                RenderersEmitter.CONSUMER_PARAMETER,
            )
            .build()
    }

    // `Box` → `RenderBox`.
    private fun getBranchName(simple: String): String = "$RENDER$simple"
}
