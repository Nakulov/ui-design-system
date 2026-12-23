package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name

private const val CALLS_SUFFIX = "RenderCalls"
private const val BRIDGE_SUFFIX = "RenderersBridge"
private const val CALLS = "calls"
private const val CALL_FORMAT = "%N.%N(\n⇥%N,\n%N,\n%N,\n⇤)\n"

// Мост спеки `Render` (docs/project/architecture/README.md, «Правила»): `mockk` не подменяет `@Composable`-функцию,
// поэтому `<База>RenderersBridge` передаёт каждый вызов интерфейса отрисовки в обычный `<База>RenderCalls` — его мокает
// спека. Функция моста — имя реализации с маленькой буквы, модель — базовым типом.
internal class RenderCallsEmitter(
    private val names: KotlinNames,
    private val renderers: RenderersEmitter,
) {

    fun getCallsClass(base: Name): ClassName = ClassName(names.getPackage(base), "${base.simple}$CALLS_SUFFIX")

    fun getBridgeClass(base: Name): ClassName = ClassName(names.getPackage(base), "${base.simple}$BRIDGE_SUFFIX")

    fun getCalls(base: Declaration.BaseType, implementations: List<Declaration.ObjectType>): TypeSpec {
        val builder = TypeSpec.interfaceBuilder(getCallsClass(base.name))
        val simples = implementations.map { implementation ->
            implementation.name
                .simple
        } + RenderersEmitter.OTHER
        simples.forEach { simple ->
            val function = FunSpec.builder(KotlinNames.toCamel(simple))
                .addModifiers(KModifier.ABSTRACT)
                .addParameters(renderers.getParameters(base, names.getClassName(base.name)))
                .build()
            builder.addFunction(function)
        }
        return builder.build()
    }

    fun getBridge(base: Declaration.BaseType, implementations: List<Declaration.ObjectType>): TypeSpec {
        val calls = getCallsClass(base.name)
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
        val builder = TypeSpec.classBuilder(getBridgeClass(base.name))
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
            KotlinNames.toCamel(simple),
            renderers.getComponentParameter(base),
            RenderersEmitter.MODIFIER_PARAMETER,
            RenderersEmitter.CONSUMER_PARAMETER,
        )
        .build()
}
