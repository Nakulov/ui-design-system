package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Name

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
    private val bases = BaseEmitter(fields)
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
    )
    private val roles = RoleEmitter(names, types)
    private val named = NamedEmitter(
        fields,
        requires,
        annotations,
    )

    fun makeFiles(): List<TextFile> = declarations.flatMap { declaration ->
        getTypes(declaration).map { type -> makeTypeFile(declaration.name, type) }
    }
        .map { spec -> files.toTextFile(spec) }
        .sortedBy { file -> file.path }

    private fun getTypes(declaration: Declaration): List<TypeSpec> = when (declaration) {
        is Declaration.ObjectType -> listOf(objects.getType(declaration))
        is Declaration.BaseType -> listOf(bases.getType(declaration))
        is Declaration.EnumType -> listOf(enums.getType(declaration))
        is Declaration.UnionType -> listOf(unions.getType(declaration))
        is Declaration.RoleType -> listOf(roles.getType(declaration))
        is Declaration.NamedType -> listOf(named.getType(declaration))
    }

    private fun makeTypeFile(name: Name, type: TypeSpec): FileSpec =
        files.makeSpec(names.getPackage(name), requireNotNull(type.name))
            .addType(type)
            .build()
}
