package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.STRING
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.reading.Constructs

private const val SAMPLE_PREFIX = "Sample"
private const val JSON_PAYLOAD = "JsonPayload"
private const val JSON_OBJECT = "SampleJson"
private const val JSON_PROPERTY = "json"
private const val VALUE_MESSAGE = "образцы проверяют только имена ролей"
private const val JSON_FORMAT = "%T·{\n⇥%Lpayload<%T>()\n⇤}"
private const val ROLES_FORMAT = "%M(\n⇥%L⇤)\n"
private const val ROLE_FORMAT = "%T(name·=·%S),\n"
private const val THROW_FORMAT = "throw·%T(/*·message·=·*/·%S)"
private const val KOTLIN_PACKAGE = "kotlin"
private const val UNSUPPORTED_CLASS = "UnsupportedOperationException"
private val UNSUPPORTED = ClassName(KOTLIN_PACKAGE, UNSUPPORTED_CLASS)

// Роли демо-темы для спек на образцах: тестовый класс на роль контрактов только с именем — образцы проверяют имена
// ролей, величины задаёт тема продукта; обращение к величине — ошибка теста, а не тихое значение. `UiDesignJson`
// регистрирует их и `JsonPayload`.
internal class SampleRoles(
    private val names: KotlinNames,
    private val types: TypeNames,
    private val roleNames: Map<String, List<String>>,
    declarations: List<Declaration>,
) {

    private val roles = declarations.filterIsInstance<Declaration.RoleType>()

    // Объект с `json` — для спеки, которой список ролей не помещается в 250 строк (KT-CLASS-10). Не функция данных
    // спеки: одна шкала цвета длиннее 40 строк (KT-FUN-7).
    fun getJsonClass(): ClassName = names.getRootClass(JSON_OBJECT)

    fun getJsonObject(): TypeSpec {
        val json = PropertySpec.builder(JSON_PROPERTY, KotlinNames.JSON)
            .initializer(getJson())
            .build()
        return TypeSpec.objectBuilder(getJsonClass())
            .addModifiers(KModifier.INTERNAL)
            .addProperty(json)
            .build()
    }

    fun getTypes(): List<TypeSpec> = roles.map { role -> getSampleRole(role) }

    fun getJson(): CodeBlock {
        val registrations = CodeBlock.builder()
        roles.forEach { role -> registrations.add(getRolesCall(role)) }
        return CodeBlock.of(
            JSON_FORMAT,
            names.getRootClass(KotlinNames.ENTRY),
            registrations.build(),
            names.getRuntimeClass(JSON_PAYLOAD),
        )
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
            .addModifiers(KModifier.INTERNAL, KModifier.DATA)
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
}
