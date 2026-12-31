package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name

private const val PRODUCT_CASE = "компонент продукта → Other"
private const val READ_SAMPLE_FUNCTION = "readSample"
private const val COMPOSE_ONCE_FUNCTION = "composeOnce"
private const val ELEMENT_CLASS = "Element"
private const val CALL_CONSUMER = "callConsumer"
private const val CONSUMER_SUFFIX = "Consumer"
private const val SPEC_FORMAT = "{\n⇥isolationMode·=·%T.InstancePerRoot\n\nval·json·=·%T.json\n" +
    "val·modifier:·%T·=·object·:·%T·{}\nval·interactionConsumer·=·%M<%T>()\n" +
    "val·calls·=·%M<%T>(relaxUnitFun·=·true)\nval·renderers·=·%T(calls)\n%L⇤}"
private const val CONSUMER_FORMAT = "val·%N·=·{·component:·%T·->\n⇥%L⇤}\n"
private const val CALL_FORMAT = "calls.%N(\n⇥component,\nmodifier,\ninteractionConsumer,\n⇤)\n"
private const val SAMPLES_FORMAT = "\n%M(\n⇥nameFn·=·{·case·->·\"Render: \${case.arg1}\"·},\n%L⇤)·{·" +
    "resource,·%N·->\n⇥val·component·=·json.%M<%T>(resource)\n%L⇤}\n"
private const val CASE_FORMAT = "%M(arg1·=·%S,·arg2·=·%N),\n"
private const val PRODUCT_FORMAT = "\ngiven(name·=·%S)·{\n⇥val·sample·=·json.%M<%T>(resource·=·%S)\n" +
    "val·component·=·object·:·%T·by·sample·{}\n%L⇤}\n"
private const val RENDER_FORMAT = "%M·{\n⇥%M·{\n⇥renderers.%M(\n⇥component,\nmodifier,\n" +
    "interactionConsumer,\n⇤)\n⇤}\n%M·{\n⇥%M·{\n⇥%L⇤}\n⇤}\n⇤}\n"
private const val CALL_CONSUMER_FORMAT = "%N(component)\n"
private const val SPEC_PACKAGE = "io.kotest.core.spec"
private const val KOTESTKIT_PACKAGE = "io.github.nakulov.kotestkit"
private const val MOCKK_PACKAGE = "io.mockk"
private const val ISOLATION_MODE_CLASS = "IsolationMode"
private const val WITH_GIVENS_FUNCTION = "withGivens"
private const val CASE_FUNCTION = "case"
private const val WHEN_FUNCTION = "when"
private const val THEN_FUNCTION = "then"
private const val MOCKK_FUNCTION = "mockk"
private const val VERIFY_SEQUENCE_FUNCTION = "verifySequence"
private val ISOLATION_MODE = ClassName(SPEC_PACKAGE, ISOLATION_MODE_CLASS)
private val WITH_GIVENS = MemberName(KOTESTKIT_PACKAGE, WITH_GIVENS_FUNCTION)
private val CASE = MemberName(KOTESTKIT_PACKAGE, CASE_FUNCTION)
private val WHEN = MemberName(KOTESTKIT_PACKAGE, WHEN_FUNCTION)
private val THEN = MemberName(KOTESTKIT_PACKAGE, THEN_FUNCTION)
private val MOCKK = MemberName(MOCKK_PACKAGE, MOCKK_FUNCTION)
private val VERIFY_SEQUENCE = MemberName(MOCKK_PACKAGE, VERIFY_SEQUENCE_FUNCTION)

// Спека `Render` для desktopTest модуля renderers (docs/project/architecture/README.md, «Правила»): на базовую модель
// — мост к моку и спека, которая разбирает каждый образец реализации, вызывает `Render` в композиции и проверяет
// вызов функции этой реализации; компонент продукта — объект с делегированием первому образцу — уходит в `Other`.
// Случай образца — одна строка: ожидаемый вызов — лямбда на реализацию. `readSample` и `composeOnce` — рукописные
// функции desktopTest, `json` с тестовыми ролями — объект `SampleJson`.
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
        val roleTypes = roles.getTypes() + roles.getJsonObject()
        val roleFiles = roleTypes.map { type -> makeFile(basePackage, type) }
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
        val paths = getSamplePaths(found)
        val tests = CodeBlock.builder()
        if (paths.isNotEmpty()) {
            val (path, _) = paths.first()
            tests.add(getSampleCases(base, paths))
                .add(getProductCase(base, path))
        }
        return TypeSpec.classBuilder(names.getRenderersSpecClass(base.name))
            .superclass(KotlinNames.BEHAVIOR_SPEC)
            .addSuperclassConstructorParameter(
                SPEC_FORMAT,
                ISOLATION_MODE,
                roles.getJsonClass(),
                KotlinNames.MODIFIER,
                KotlinNames.MODIFIER
                    .nestedClass(ELEMENT_CLASS),
                MOCKK,
                renderers.consumerType,
                MOCKK,
                names.getCallsClass(base.name),
                names.getBridgeClass(base.name),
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

    private fun getSampleCases(base: Declaration.BaseType, paths: List<Pair<String, Name>>): CodeBlock {
        val baseClass = names.getClassName(base.name)
        val consumers = CodeBlock.builder()
        paths.map { (_, implementation) -> implementation.simple }
            .distinct()
            .forEach { simple ->
                consumers.add(
                    CONSUMER_FORMAT,
                    getConsumerName(simple),
                    baseClass,
                    getCall(simple),
                )
            }
        val cases = CodeBlock.builder()
        paths.forEach { (path, implementation) ->
            cases.add(
                CASE_FORMAT,
                CASE,
                path,
                getConsumerName(implementation.simple),
            )
        }
        val test = CodeBlock.of(
            SAMPLES_FORMAT,
            WITH_GIVENS,
            cases.build(),
            CALL_CONSUMER,
            readSample,
            baseClass,
            getRenderCheck(base, CodeBlock.of(CALL_CONSUMER_FORMAT, CALL_CONSUMER)),
        )
        return consumers.add(test)
            .build()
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
            getRenderCheck(base, getCall(RenderersEmitter.OTHER)),
        )
    }

    private fun getCall(simple: String): CodeBlock = CodeBlock.of(CALL_FORMAT, calls.getCallName(simple))

    // Ожидаемый вызов реализации `Box` — `boxConsumer` (KT-NAME-11).
    private fun getConsumerName(simple: String): String = "${calls.getCallName(simple)}$CONSUMER_SUFFIX"

    private fun getRenderCheck(base: Declaration.BaseType, call: CodeBlock): CodeBlock = CodeBlock.of(
        RENDER_FORMAT,
        WHEN,
        composeOnce,
        MemberName(names.getPackage(base.name), RenderEmitter.RENDER),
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
