package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.linking.TypeUse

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
    private val requires = RequireCode(
        declarations = declarations.associateBy { declaration -> declaration.name },
        types,
        values,
    )
    private val fields = FieldCode(
        types,
        values,
        annotations,
    )
    private val objects = ObjectEmitter(
        names = names,
        fields = fields,
        requires = requires,
        annotations = annotations,
    )
    private val bases = BaseEmitter(fields, annotations)
    private val enums = EnumEmitter(
        types,
        values,
        annotations,
    )
    private val unions = UnionEmitter(
        names = names,
        types = types,
        values = values,
        fields = fields,
        requires = requires,
        annotations = annotations,
    )
    private val opens = OpenEmitter(names, fields)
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
    private val serializers = SerializerEmitter(names, types)
    private val registration = RegistrationEmitter(names, types)
    private val named = NamedEmitter(
        fields,
        requires,
        annotations,
    )

    fun makeFiles(): List<TextFile> {
        val own = declarations.flatMap { declaration ->
            getTypes(declaration).map { type -> makeTypeFile(declaration.name, type) }
        }
        val narrowed = getNarrowedTypes().map { (union, type) -> makeTypeFile(union, type) }
        val registrations = declarations.mapNotNull { declaration -> findRegistrationFile(declaration) }
        return (own + narrowed + registrations + makeEntryFile()).map { spec -> files.toTextFile(spec) }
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

    // Рядом с типом — его сериализатор формата: у `oneOf` (кроме открытого), `base` и роли.
    private fun getTypes(declaration: Declaration): List<TypeSpec> = when (declaration) {
        is Declaration.ObjectType -> listOf(objects.getType(declaration))
        is Declaration.BaseType -> listOf(bases.getType(declaration), serializers.getBase(declaration))
        is Declaration.EnumType -> listOf(enums.getType(declaration))
        is Declaration.UnionType -> listOf(unions.getType(declaration), serializers.getUnion(declaration))
        is Declaration.OpenType -> listOf(opens.getType(declaration))
        is Declaration.InteractionType -> listOf(interactions.getType(declaration))
        is Declaration.RoleType -> listOf(roles.getType(declaration), serializers.getRole(declaration))
        is Declaration.NamedType -> listOf(named.getType(declaration))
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
