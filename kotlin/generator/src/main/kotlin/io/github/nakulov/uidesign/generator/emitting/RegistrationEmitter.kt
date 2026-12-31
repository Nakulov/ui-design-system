package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.LambdaTypeName
import com.squareup.kotlinpoet.ParameterSpec
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.TypeVariableName
import com.squareup.kotlinpoet.UNIT
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.reading.Constructs

private const val BUILDER = "UiDesignJsonBuilder"
private const val CUSTOM_ROLE = "CustomRole"
private const val ROLES = "roles"
private const val CONFIGURE = "configureConsumer"
private const val INVOKE = "invoke"
private const val EMPTY_LAMBDA = "{}"
private const val IMPLEMENTATION_FORMAT =
    "implementation(\n⇥base·=·%T::class,\ntype·=·%T::class,\nserializer·=·%M<%T>(),\n⇤)\n"
private const val ROLES_FORMAT = "roles(\n⇥type·=·%T::class,\nscale·=·%S,\nroles·=·roles.toList(),\n%L⇤)\n"
private const val CUSTOM_FORMAT = "custom·=·%T(\n⇥serializer·=·%M<%T>(),\n" +
    "roleFunction·=·{·value·->·%T(value·=·value)·},\nvalueFunction·=·{·role·->·role.value·},\n⇤),\n"
private const val BUILDER_FORMAT = "val·builder·=·%T()"
private const val REGISTER_FORMAT = "builder.%M<%T>()"
private const val CONFIGURE_FORMAT = "configureConsumer(builder)"
private const val BUILD_FORMAT = "return·builder.build()"
private const val ENTRY_KDOC = "Json моделей дизайн-системы: реализации библиотеки уже зарегистрированы, продукт " +
    "добавляет\nсвои в [configureConsumer] — `component<…>()`, роли шкал, `payload<…>()`. Повтор регистрации —\n" +
    "[IllegalArgumentException]; ошибки разбора и записи — `SerializationException`, наследник\n" +
    "[IllegalArgumentException].\n"

// Регистрация в `UiDesignJson` (docs/project/contracts/format.md, «Типы в коде»): функция на базовую модель — для
// реализаций продукта, функция на роль — для ролей продукта; точка входа регистрирует реализации библиотеки.
internal class RegistrationEmitter(
    private val names: KotlinNames,
    private val types: TypeNames,
) {

    // `component<Banner>()`: имя функции — базовая модель с маленькой буквы.
    fun getBase(declaration: Declaration.BaseType): FunSpec {
        val base = names.getClassName(declaration.name)
        val implementation = TypeVariableName(KotlinNames.PARAMETER, base)
            .copy(reified = true)
        val function = names.getBaseFunction(declaration.name)
        return FunSpec.builder(function.simpleName)
            .addModifiers(KModifier.INLINE)
            .addTypeVariable(implementation)
            .receiver(names.getJsonClass(BUILDER))
            .addCode(
                IMPLEMENTATION_FORMAT,
                base,
                implementation,
                KotlinNames.SERIALIZER,
                implementation,
            )
            .build()
    }

    // `colorRoles(primary, onPrimary)`: роли продукта списком; `custom` шкалы — `CustomRole` с типом величины.
    fun getRole(declaration: Declaration.RoleType): FunSpec {
        val role = names.getClassName(declaration.name)
        val customName = declaration.name
            .getVariantTypeName(Constructs.CUSTOM)
        val custom = if (declaration.isCustom) {
            CodeBlock.of(
                CUSTOM_FORMAT,
                names.getJsonClass(CUSTOM_ROLE),
                KotlinNames.SERIALIZER,
                types.getTypeName(declaration.valueType),
                names.getClassName(customName),
            )
        } else {
            CodeBlock.builder()
                .build()
        }
        val function = names.getRolesFunction(declaration.name)
        return FunSpec.builder(function.simpleName)
            .receiver(names.getJsonClass(BUILDER))
            .addParameter(
                ROLES,
                role,
                KModifier.VARARG,
            )
            .addCode(
                ROLES_FORMAT,
                role,
                names.getSerialName(declaration.name),
                custom,
            )
            .build()
    }

    // Точка входа: `UiDesignJson { component<Banner>() }`; реализации — пары «реализация, базовая модель».
    fun getEntry(implementations: List<Pair<Name, Name>>): TypeSpec {
        val builder = names.getJsonClass(BUILDER)
        val body = CodeBlock.builder()
            .addStatement(BUILDER_FORMAT, builder)
        implementations.forEach { (implementation, base) ->
            body.addStatement(
                REGISTER_FORMAT,
                names.getBaseFunction(base),
                names.getClassName(implementation),
            )
        }
        body.addStatement(CONFIGURE_FORMAT)
            .addStatement(BUILD_FORMAT)
        val consumer = ParameterSpec.builder(CONFIGURE, LambdaTypeName.get(receiver = builder, returnType = UNIT))
            .defaultValue(EMPTY_LAMBDA)
            .build()
        val invoke = FunSpec.builder(INVOKE)
            .addModifiers(KModifier.OPERATOR)
            .addParameter(consumer)
            .returns(KotlinNames.JSON)
            .addCode(body.build())
            .build()
        return TypeSpec.objectBuilder(KotlinNames.ENTRY)
            .addKdoc(ENTRY_KDOC)
            .addFunction(invoke)
            .build()
    }
}
