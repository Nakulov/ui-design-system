package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.linking.TypeUse
import io.github.nakulov.uidesign.generator.linking.Variant

private const val REGISTRATION = "Registration"

// Файлы — по пути: вывод детерминирован.
internal class KotlinOutput(
    basePackage: String,
    private val declarations: List<Declaration>,
) {

    private val names = KotlinNames(basePackage)
    private val files = KotlinFiles()
    private val types = TypeNames(names)
    private val values = ValueCode(names, types)
    private val annotations = SerialAnnotations(names)
    private val bounds = BoundCode(types, values)
    private val requires = RequireCode(
        declarations = declarations.associateBy { declaration -> declaration.name },
        types,
        bounds,
    )
    private val documentation = DocumentationAnnotations(names)
    private val fields = FieldCode(
        types = types,
        values = values,
        annotations = annotations,
        documentation = documentation,
    )
    private val objects = ObjectEmitter(
        names = names,
        fields = fields,
        requires = requires,
        annotations = annotations,
    )
    private val bases = BaseEmitter(fields, annotations)
    private val enums = EnumEmitter(
        types = types,
        values = values,
        annotations = annotations,
        documentation = documentation,
    )
    private val unions = UnionEmitter(
        names = names,
        types = types,
        values = values,
        fields = fields,
        requires = requires,
        annotations = annotations,
        documentation = documentation,
    )
    private val opens = OpenEmitter(
        names,
        fields,
        documentation,
    )
    private val interactions = InteractionEmitter(
        names = names,
        types = types,
        fields = fields,
    )
    private val roles = RoleEmitter(
        names,
        types,
        annotations,
    )
    private val serializers = SerializerEmitter(
        names,
        types,
        fields,
    )
    private val registration = RegistrationEmitter(names, types)
    private val named = NamedEmitter(
        fields,
        requires,
        annotations,
    )

    fun makeFiles(): List<TextFile> {
        val own = declarations.map { declaration -> makeDeclarationFile(declaration) }
        val outer = declarations.flatMap { declaration ->
            getOuterTypes(declaration).map { type -> makeTypeFile(declaration.name, type) }
        }
        val narrowed = getNarrowedTypes().map { (union, type) -> makeTypeFile(union, type) }
        val registrations = declarations.mapNotNull { declaration -> findRegistrationFile(declaration) }
        return (own + outer + narrowed + registrations + makeEntryFile()).map { spec -> files.toTextFile(spec) }
            .sortedBy { file -> file.path }
    }

    // Функция регистрации — у базовой модели и у роли: `ComponentRegistration.kt`, `ColorRoleRegistration.kt`.
    private fun findRegistrationFile(declaration: Declaration): FileSpec? {
        val function = when (declaration) {
            is Declaration.BaseType -> registration.getBase(declaration)
            is Declaration.RoleType -> registration.getRole(declaration)
            else -> return null
        }
        val simple = "${declaration.name.simple}$REGISTRATION"
        return files.makeSpec(names.getPackage(declaration.name), simple)
            .addFunction(function)
            .build()
    }

    // `UiDesignJson` в корневом пакете: регистрирует каждую реализацию базовой модели — `Text` → `Component`.
    private fun makeEntryFile(): FileSpec {
        val implementations = declarations.filterIsInstance<Declaration.ObjectType>()
            .mapNotNull { declaration -> declaration.parent?.let { parent -> declaration.name to parent } }
        val entry = names.getRootClass(KotlinNames.ENTRY)
        return files.makeSpec(entry.packageName, entry.simpleName)
            .addType(registration.getEntry(implementations))
            .build()
    }

    // Константы границ — над типом; документация контракта — первой из его аннотаций.
    private fun makeDeclarationFile(declaration: Declaration): FileSpec {
        val builder = getType(declaration).toBuilder()
        builder.annotations
            .addAll(index = 0, elements = documentation.getAnnotations(declaration.documentation))
        val type = builder.build()
        return files.makeSpec(names.getPackage(declaration.name), requireNotNull(type.name))
            .addProperties(getConstants(declaration))
            .addType(type)
            .build()
    }

    private fun getConstants(declaration: Declaration): List<PropertySpec> = when (declaration) {
        is Declaration.ObjectType -> bounds.getConstants(declaration.fields, owner = null)

        is Declaration.NamedType -> bounds.getConstants(named.getFields(declaration), owner = null)

        is Declaration.UnionType ->
            declaration.variants
                .filterIsInstance<Variant.Data>()
                .flatMap { variant -> bounds.getConstants(variant.fields, variant.name) }

        else -> emptyList()
    }

    // Рядом с типом — его сериализатор формата и типы открытого интерфейса или роли.
    private fun getOuterTypes(declaration: Declaration): List<TypeSpec> {
        val variants = when (declaration) {
            is Declaration.OpenType -> opens.getVariants(declaration)
            is Declaration.RoleType -> listOfNotNull(roles.findCustom(declaration))
            else -> emptyList()
        }
        return listOfNotNull(findSerializer(declaration)) + variants
    }

    private fun getType(declaration: Declaration): TypeSpec = when (declaration) {
        is Declaration.ObjectType -> objects.getType(declaration)
        is Declaration.BaseType -> bases.getType(declaration)
        is Declaration.EnumType -> enums.getType(declaration)
        is Declaration.UnionType -> unions.getType(declaration)
        is Declaration.OpenType -> opens.getType(declaration)
        is Declaration.InteractionType -> interactions.getType(declaration)
        is Declaration.RoleType -> roles.getType(declaration)
        is Declaration.NamedType -> named.getType(declaration)
    }

    // Сериализатор формата — у `oneOf` (кроме открытого), `base` и роли.
    private fun findSerializer(declaration: Declaration): TypeSpec? = when (declaration) {
        is Declaration.BaseType -> serializers.getBase(declaration)

        is Declaration.UnionType -> serializers.getUnion(declaration)

        is Declaration.RoleType -> serializers.getRole(declaration)

        is Declaration.ObjectType,
        is Declaration.EnumType,
        is Declaration.OpenType,
        is Declaration.InteractionType,
        is Declaration.NamedType,
        -> null
    }

    // Сериализатор — на пару «oneOf, вариант», сколько бы полей ни сужали тип до неё; лежит рядом с oneOf.
    private fun getNarrowedTypes(): List<Pair<Name, TypeSpec>> {
        val unionsByName = declarations.filterIsInstance<Declaration.UnionType>()
            .associateBy { union -> union.name }
        return declarations.filterIsInstance<Declaration.ObjectType>()
            .flatMap { declaration -> declaration.fields }
            .filter { field -> field.isNarrowed }
            .map { field -> field.type }
            .filterIsInstance<TypeUse.Declared>()
            .distinct()
            .map { type ->
                val union = unionsByName.getValue(type.name)
                val variant = union.variants
                    .first { variant -> variant.name == type.variant }
                type.name to serializers.getNarrowed(union, variant)
            }
    }

    private fun makeTypeFile(name: Name, type: TypeSpec): FileSpec =
        files.makeSpec(names.getPackage(name), requireNotNull(type.name))
            .addType(type)
            .build()
}
