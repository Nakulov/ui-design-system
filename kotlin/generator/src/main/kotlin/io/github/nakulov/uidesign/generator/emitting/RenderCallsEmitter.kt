package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration

private const val CALLS = "calls"
private const val CALL_FORMAT = "%N.%N(\n⇥%N,\n%N,\n%N,\n⇤)\n"

// Мост спеки `Render` (docs/project/architecture/README.md, «Правила»): `mockk` не подменяет `@Composable`-функцию,
// поэтому `<База>RenderersBridge` передаёт каждый вызов интерфейса отрисовки в обычный `<База>RenderCalls` — его мокает
// спека. Модель — базовым типом.
internal class RenderCallsEmitter(
    private val names: KotlinNames,
    private val renderers: RenderersEmitter,
) {

    fun getCalls(base: Declaration.BaseType, implementations: List<Declaration.ObjectType>): TypeSpec {
        val builder = TypeSpec.interfaceBuilder(names.getCallsClass(base.name))
            .addModifiers(KModifier.INTERNAL)
        val simples = implementations.map { implementation ->
            implementation.name
                .simple
        } + RenderersEmitter.OTHER
        simples.forEach { simple ->
            val function = FunSpec.builder(getCallName(simple))
                .addModifiers(KModifier.ABSTRACT)
                .addParameters(renderers.getParameters(base, names.getClassName(base.name)))
                .build()
            builder.addFunction(function)
        }
        return builder.build()
    }

    fun getBridge(base: Declaration.BaseType, implementations: List<Declaration.ObjectType>): TypeSpec {
        val calls = names.getCallsClass(base.name)
        val constructor = FunSpec.constructorBuilder()
            .addParameter(CALLS, calls)
            .build()
        val property = PropertySpec.builder(
            CALLS,
            calls,
            KModifier.PRIVATE,
        )
            .initializer(KotlinNames.NAME_FORMAT, CALLS)
            .build()
        val builder = TypeSpec.classBuilder(names.getBridgeClass(base.name))
            .addModifiers(KModifier.INTERNAL)
            .primaryConstructor(constructor)
            .addProperty(property)
            .addSuperinterface(names.getRenderersClass(base.name))
        implementations.forEach { implementation ->
            val simple = implementation.name
                .simple
            val function = getOverride(
                base,
                simple,
                names.getClassName(implementation.name),
            )
            builder.addFunction(function)
        }
        val other = getOverride(
            base,
            RenderersEmitter.OTHER,
            names.getClassName(base.name),
        )
        return builder.addFunction(other)
            .build()
    }

    // Функция моста — имя функции интерфейса отрисовки с маленькой буквы: `Box` → `box`, `Other` → `other`.
    fun getCallName(simple: String): String = KotlinNames.toCamel(simple)

    private fun getOverride(
        base: Declaration.BaseType,
        simple: String,
        type: ClassName,
    ): FunSpec = FunSpec.builder(simple)
        .addModifiers(KModifier.OVERRIDE)
        .addAnnotation(KotlinNames.COMPOSABLE)
        .addParameters(renderers.getParameters(base, type))
        .addCode(
            CALL_FORMAT,
            CALLS,
            getCallName(simple),
            renderers.getComponentParameter(base),
            RenderersEmitter.MODIFIER_PARAMETER,
            RenderersEmitter.CONSUMER_PARAMETER,
        )
        .build()
}
