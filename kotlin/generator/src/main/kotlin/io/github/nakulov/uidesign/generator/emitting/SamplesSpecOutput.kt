package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.MemberName
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.reading.Constructs

private const val SPEC = "SamplesSpec"
private const val SAMPLE_PREFIX = "Sample"
private const val SAMPLES = "samples"
private const val SAMPLE_DEPTH = 4
private const val SAMPLES_INDEX = 2
private const val PATH_SEPARATOR = "/"
private const val JSON_PAYLOAD = "JsonPayload"
private const val VALUE_MESSAGE = "образцы проверяют только имена ролей"
private const val SPEC_FORMAT = "{\n⇥%M(\n⇥json·=·%L,\n⇤)·{\n⇥%L⇤}\n⇤}"
private const val JSON_FORMAT = "%T·{\n⇥%Lpayload<%T>()\n⇤}"
private const val ROLES_FORMAT = "%M(\n⇥%L⇤)\n"
private const val ROLE_FORMAT = "%T(name·=·%S),\n"
private const val TEST_FORMAT = "shouldRoundTripTest<%T>(resource·=·%S)\n"
private const val THROW_FORMAT = "throw·%T(%S)"
private const val KOTEST_PACKAGE = "io.kotest.core.spec.style"
private const val BEHAVIOR_SPEC_CLASS = "BehaviorSpec"
private const val KIT_PACKAGE = "io.github.nakulov.kotestkit.serialization"
private const val WITH_JSON_FUNCTION = "withJson"
private const val KOTLIN_PACKAGE = "kotlin"
private const val UNSUPPORTED_CLASS = "UnsupportedOperationException"
private val BEHAVIOR_SPEC = ClassName(KOTEST_PACKAGE, BEHAVIOR_SPEC_CLASS)
private val WITH_JSON = MemberName(KIT_PACKAGE, WITH_JSON_FUNCTION)
private val UNSUPPORTED = ClassName(KOTLIN_PACKAGE, UNSUPPORTED_CLASS)

// Спека образцов для desktopTest (docs/project/architecture/README.md): каждый `<слой>/<сущность>/samples/*.json`
// разбирается и записывается через `UiDesignJson` с ролями демо-темы. Роли — тестовые классы с одним именем:
// образцы проверяют имена ролей, величины ролей задаёт тема продукта.
internal class SamplesSpecOutput(
    basePackage: String,
    private val declarations: List<Declaration>,
    private val roleNames: Map<String, List<String>>,
    private val contractPaths: List<String>,
) {

    private val names = KotlinNames(basePackage)
    private val files = KotlinFiles()
    private val types = TypeNames(names)

    fun makeFiles(): List<TextFile> {
        val roles = declarations.filterIsInstance<Declaration.RoleType>()
        return (roles.map { role -> getSampleRole(role) } + getSpec(roles)).map { type -> makeFile(type) }
            .sortedBy { file -> file.path }
    }

    private fun getSpec(roles: List<Declaration.RoleType>): TypeSpec {
        val registrations = CodeBlock.builder()
        roles.forEach { role -> registrations.add(getRolesCall(role)) }
        val json = CodeBlock.of(
            JSON_FORMAT,
            names.getRootClass(KotlinNames.ENTRY),
            registrations.build(),
            names.getRuntimeClass(JSON_PAYLOAD),
        )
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
                json,
                tests.build(),
            )
            .build()
    }

    private fun getRolesCall(role: Declaration.RoleType): CodeBlock {
        val items = CodeBlock.builder()
        roleNames.getValue(role.name.simple)
            .forEach { name ->
                items.add(
                    ROLE_FORMAT,
                    getSampleRoleClass(role),
                    name,
                )
            }
        return CodeBlock.of(
            ROLES_FORMAT,
            names.getRolesFunction(role.name),
            items.build(),
        )
    }

    // Образец — `<слой>/<сущность>/samples/<имя>.json`; путь ресурса — путь образца от contracts/. Образец открытого
    // `oneOf` не разбирается: классы вариантов задают наборы (format.md, «Композиция типов», правило 8).
    private fun getSamples(): List<Pair<String, Name>> {
        val types = declarations.filter { declaration -> isEntityType(declaration) }
            .associateBy { declaration -> declaration.name.entity }
        return contractPaths.map { path -> path.split(PATH_SEPARATOR) }
            .filter { parts -> parts.size == SAMPLE_DEPTH && parts[SAMPLES_INDEX] == SAMPLES }
            .map { parts -> parts.joinToString(separator = PATH_SEPARATOR) to types.getValue(getEntity(parts)) }
            .filterNot { (_, declaration) -> declaration is Declaration.OpenType }
            .map { (path, declaration) -> path to getRoot(declaration) }
    }

    private fun getEntity(parts: List<String>): String = parts.take(n = SAMPLES_INDEX)
        .joinToString(separator = PATH_SEPARATOR)

    // Публичный тип сущности — с именем сущности: `components/textField` → `TextField`, `core/event` → `Event`.
    private fun isEntityType(declaration: Declaration): Boolean {
        val name = declaration.name
        val entity = name.entity
            .substringAfterLast(delimiter = PATH_SEPARATOR)
        return name.simple == KotlinNames.toPascal(entity)
    }

    // Корень разбора: у реализации — её базовая модель (`Text` → `Component`), иначе — сам тип (`Event`, `Layout`).
    private fun getRoot(declaration: Declaration): Name =
        (declaration as? Declaration.ObjectType)?.parent ?: declaration.name

    // Роль только с именем: величину образцы не читают, обращение к ней — ошибка теста, а не тихое значение.
    private fun getSampleRole(role: Declaration.RoleType): TypeSpec {
        val constructor = FunSpec.constructorBuilder()
            .addParameter(Constructs.NAME, STRING)
            .build()
        val name = PropertySpec.builder(
            Constructs.NAME,
            STRING,
            KModifier.OVERRIDE,
        )
            .initializer(KotlinNames.NAME_FORMAT, Constructs.NAME)
            .build()
        val getter = FunSpec.getterBuilder()
            .addStatement(
                THROW_FORMAT,
                UNSUPPORTED,
                VALUE_MESSAGE,
            )
            .build()
        val value = PropertySpec.builder(
            Constructs.VALUE,
            types.getTypeName(role.valueType),
            KModifier.OVERRIDE,
        )
            .getter(getter)
            .build()
        return TypeSpec.classBuilder(getSampleRoleClass(role))
            .addModifiers(KModifier.DATA)
            .primaryConstructor(constructor)
            .addProperty(name)
            .addProperty(value)
            .addSuperinterface(names.getClassName(role.name))
            .build()
    }

    private fun getSampleRoleClass(role: Declaration.RoleType): ClassName {
        val simple = "$SAMPLE_PREFIX${role.name.simple}"
        return names.getRootClass(simple)
    }

    private fun makeFile(type: TypeSpec): TextFile {
        val root = names.getRootClass(KotlinNames.ENTRY)
        val spec = files.makeSpec(root.packageName, requireNotNull(type.name))
            .addType(type)
            .build()
        return files.toTextFile(spec)
    }
}
