package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name

private const val SPEC = "SamplesSpec"
private const val SPEC_FORMAT = "{\n⇥%M(\n⇥json·=·%L,\n⇤)·{\n⇥%L⇤}\n⇤}"
private const val TEST_FORMAT = "shouldRoundTripTest<%T>(resource·=·%S)\n"
private const val KOTEST_PACKAGE = "io.kotest.core.spec.style"
private const val BEHAVIOR_SPEC_CLASS = "BehaviorSpec"
private const val KIT_PACKAGE = "io.github.nakulov.kotestkit.serialization"
private const val WITH_JSON_FUNCTION = "withJson"
private val BEHAVIOR_SPEC = ClassName(KOTEST_PACKAGE, BEHAVIOR_SPEC_CLASS)
private val WITH_JSON = MemberName(KIT_PACKAGE, WITH_JSON_FUNCTION)

// Спека образцов для desktopTest (docs/project/architecture/README.md): каждый `<слой>/<сущность>/samples/*.json`
// разбирается и записывается через `UiDesignJson` с ролями демо-темы (`SampleRoles`).
internal class SamplesSpecOutput(
    basePackage: String,
    declarations: List<Declaration>,
    roleNames: Map<String, List<String>>,
    contractPaths: List<String>,
) {

    private val names = KotlinNames(basePackage)
    private val files = KotlinFiles()
    private val roles = SampleRoles(
        names = names,
        types = TypeNames(names),
        roleNames = roleNames,
        declarations = declarations,
    )
    private val samples = ContractSamples(declarations, contractPaths)

    fun makeFiles(): List<TextFile> = (roles.getTypes() + getSpec()).map { type -> makeFile(type) }
        .sortedBy { file -> file.path }

    private fun getSpec(): TypeSpec {
        val tests = CodeBlock.builder()
        getSamples().forEach { (path, root) ->
            tests.add(
                TEST_FORMAT,
                names.getClassName(root),
                path,
            )
        }
        return TypeSpec.classBuilder(SPEC)
            .superclass(BEHAVIOR_SPEC)
            .addSuperclassConstructorParameter(
                SPEC_FORMAT,
                WITH_JSON,
                roles.getJson(),
                tests.build(),
            )
            .build()
    }

    // Образец открытого `oneOf` не разбирается: классы вариантов задают наборы (format.md, «Композиция типов»,
    // правило 8).
    private fun getSamples(): List<Pair<String, Name>> = samples.getSamples()
        .filterNot { (_, declaration) -> declaration is Declaration.OpenType }
        .map { (path, declaration) -> path to getRoot(declaration) }

    // Корень разбора: у реализации — её базовая модель (`Text` → `Component`), иначе — сам тип (`Event`, `Layout`).
    private fun getRoot(declaration: Declaration): Name =
        (declaration as? Declaration.ObjectType)?.parent ?: declaration.name

    private fun makeFile(type: TypeSpec): TextFile {
        val root = names.getRootClass(KotlinNames.ENTRY)
        val spec = files.makeSpec(root.packageName, requireNotNull(type.name))
            .addType(type)
            .build()
        return files.toTextFile(spec)
    }
}
