package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name

private const val SPEC_SUFFIX = "RenderersSpec"
private const val PRODUCT_CASE = "компонент продукта → Other"
private const val READ_SAMPLE_FUNCTION = "readSample"
private const val COMPOSE_ONCE_FUNCTION = "composeOnce"
private const val ELEMENT_CLASS = "Element"
private const val SPEC_FORMAT = "{\n⇥isolationMode·=·%T.InstancePerRoot\n\nval·json·=·%L\n" +
    "val·modifier:·%T·=·object·:·%T·{}\nval·interactionConsumer·=·%M<%T>()\n" +
    "val·calls·=·%M<%T>(relaxUnitFun·=·true)\nval·renderers·=·%T(calls)\n%L⇤}"
private const val SAMPLE_FORMAT = "\ngiven(name·=·%S)·{\n⇥val·component·=·json.%M<%T>(resource·=·%S)\n%L"
private const val PRODUCT_FORMAT = "\ngiven(name·=·%S)·{\n⇥val·sample·=·json.%M<%T>(resource·=·%S)\n" +
    "val·component·=·object·:·%T·by·sample·{}\n%L"
private const val RENDER_FORMAT = "%M·{\n⇥%M·{·renderers.%M(component,·modifier,·interactionConsumer)·}\n" +
    "%M·{\n⇥%M·{·calls.%N(component,·modifier,·interactionConsumer)·}\n⇤}\n⇤}\n⇤}\n"
private const val SPEC_PACKAGE = "io.kotest.core.spec"
private const val STYLE_PACKAGE = "io.kotest.core.spec.style"
private const val KIT_PACKAGE = "io.github.nakulov.kotestkit"
private const val MOCKK_PACKAGE = "io.mockk"
private const val BEHAVIOR_SPEC_CLASS = "BehaviorSpec"
private const val ISOLATION_MODE_CLASS = "IsolationMode"
private const val WHEN_FUNCTION = "when"
private const val THEN_FUNCTION = "then"
private const val MOCKK_FUNCTION = "mockk"
private const val VERIFY_SEQUENCE_FUNCTION = "verifySequence"
private val BEHAVIOR_SPEC = ClassName(STYLE_PACKAGE, BEHAVIOR_SPEC_CLASS)
private val ISOLATION_MODE = ClassName(SPEC_PACKAGE, ISOLATION_MODE_CLASS)
private val WHEN = MemberName(KIT_PACKAGE, WHEN_FUNCTION)
private val THEN = MemberName(KIT_PACKAGE, THEN_FUNCTION)
private val MOCKK = MemberName(MOCKK_PACKAGE, MOCKK_FUNCTION)
private val VERIFY_SEQUENCE = MemberName(MOCKK_PACKAGE, VERIFY_SEQUENCE_FUNCTION)

// Спека `Render` для desktopTest модуля renderers (docs/project/architecture/README.md, «Правила»): на базовую модель
// — мост к моку и спека, которая разбирает каждый образец реализации, вызывает `Render` в композиции и проверяет
// вызов функции этой реализации; компонент продукта — объект с делегированием первому образцу — уходит в `Other`.
// `readSample` и `composeOnce` — рукописные функции desktopTest, роли — тестовые, как в спеке образцов.
internal class RenderersSpecOutput(
    private val basePackage: String,
    private val declarations: List<Declaration>,
    roleNames: Map<String, List<String>>,
    contractPaths: List<String>,
) {

    private val names = KotlinNames(basePackage)
    private val files = KotlinFiles()
    private val renderers = RenderersEmitter(names)
    private val calls = RenderCallsEmitter(names, renderers)
    private val implementations = BaseImplementations(declarations)
    private val roles = SampleRoles(
        names = names,
        types = TypeNames(names),
        roleNames = roleNames,
        declarations = declarations,
    )
    private val samples = ContractSamples(declarations, contractPaths)
    private val readSample = MemberName(basePackage, READ_SAMPLE_FUNCTION)
    private val composeOnce = MemberName(basePackage, COMPOSE_ONCE_FUNCTION)

    // Без базовой модели спеки нет — тестовые роли не нужны.
    fun makeFiles(): List<TextFile> {
        val bases = declarations.filterIsInstance<Declaration.BaseType>()
        if (bases.isEmpty()) return emptyList()
        val roleFiles = roles.getTypes()
            .map { type -> makeFile(basePackage, type) }
        val baseFiles = bases.flatMap { base -> makeBaseFiles(base) }
        return (roleFiles + baseFiles).sortedBy { file -> file.path }
    }

    private fun makeBaseFiles(base: Declaration.BaseType): List<TextFile> {
        val found = implementations.getImplementations(base)
        val packageName = names.getPackage(base.name)
        return listOf(
            calls.getCalls(base, found),
            calls.getBridge(base, found),
            getSpec(base, found),
        ).map { type -> makeFile(packageName, type) }
    }

    private fun getSpec(base: Declaration.BaseType, found: List<Declaration.ObjectType>): TypeSpec {
        val baseClass = names.getClassName(base.name)
        val paths = getSamplePaths(found)
        val tests = CodeBlock.builder()
        paths.forEach { (path, implementation) ->
            tests.add(
                SAMPLE_FORMAT,
                path,
                readSample,
                baseClass,
                path,
                getRenderCheck(base, KotlinNames.toCamel(implementation.simple)),
            )
        }
        paths.firstOrNull()?.let { (path, _) -> tests.add(getProductCase(base, path)) }
        return TypeSpec.classBuilder(ClassName(baseClass.packageName, "${base.name.simple}$SPEC_SUFFIX"))
            .superclass(BEHAVIOR_SPEC)
            .addSuperclassConstructorParameter(
                SPEC_FORMAT,
                ISOLATION_MODE,
                roles.getJson(),
                KotlinNames.MODIFIER,
                KotlinNames.MODIFIER
                    .nestedClass(ELEMENT_CLASS),
                MOCKK,
                renderers.consumerType,
                MOCKK,
                calls.getCallsClass(base.name),
                calls.getBridgeClass(base.name),
                tests.build(),
            )
            .build()
    }

    // Образцы реализаций этой базовой модели: путь ресурса и имя реализации, в порядке путей.
    private fun getSamplePaths(found: List<Declaration.ObjectType>): List<Pair<String, Name>> {
        val implementationNames = found.map { implementation -> implementation.name }
            .toSet()
        return samples.getSamples()
            .filter { (_, declaration) -> declaration.name in implementationNames }
            .map { (path, declaration) -> path to declaration.name }
    }

    // Класс объекта — не из библиотеки, поэтому `Render` выбирает `Other`; поля — из образца.
    private fun getProductCase(base: Declaration.BaseType, path: String): CodeBlock {
        val baseClass = names.getClassName(base.name)
        return CodeBlock.of(
            PRODUCT_FORMAT,
            PRODUCT_CASE,
            readSample,
            baseClass,
            path,
            baseClass,
            getRenderCheck(base, KotlinNames.toCamel(RenderersEmitter.OTHER)),
        )
    }

    private fun getRenderCheck(base: Declaration.BaseType, call: String): CodeBlock = CodeBlock.of(
        RENDER_FORMAT,
        WHEN,
        composeOnce,
        MemberName(names.getPackage(base.name), RenderersEmitter.RENDER),
        THEN,
        VERIFY_SEQUENCE,
        call,
    )

    private fun makeFile(packageName: String, type: TypeSpec): TextFile {
        val spec = files.makeSpec(packageName, requireNotNull(type.name))
            .addType(type)
            .build()
        return files.toTextFile(spec)
    }
}
