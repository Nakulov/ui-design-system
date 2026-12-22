package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.TypeSpec
import io.github.nakulov.uidesign.generator.files.TextFile
import io.github.nakulov.uidesign.generator.linking.Declaration

private const val COMMENT = "Сгенерировано из contracts/: не править."
private const val INDENT = "    "

// Файлы — по пути: вывод детерминирован.
internal class KotlinOutput(
    basePackage: String,
    private val declarations: List<Declaration>,
) {

    private val names = KotlinNames(basePackage)
    private val types = TypeNames(names)
    private val values = ValueCode(names, types)
    private val requires = RequireCode(
        declarations = declarations.associateBy { declaration -> declaration.name },
        types = types,
        values = values,
    )
    private val fields = FieldCode(types, values)
    private val objects = ObjectEmitter(
        names,
        fields,
        requires,
    )
    private val bases = BaseEmitter(fields)
    private val enums = EnumEmitter(types, values)
    private val unions = UnionEmitter(
        names = names,
        types = types,
        values = values,
        fields = fields,
        requires = requires,
    )
    private val roles = RoleEmitter(names, types)
    private val named = NamedEmitter(fields, requires)

    fun makeFiles(): List<TextFile> = declarations.map { declaration -> makeFile(declaration) }
        .sortedBy { file -> file.path }

    private fun makeFile(declaration: Declaration): TextFile {
        val packageName = names.getPackage(declaration.name)
        val simple = declaration.name.simple
        val spec = FileSpec.builder(packageName, simple)
            .addFileComment(COMMENT)
            .addKotlinDefaultImports(includeJvm = false, includeJs = false)
            .indent(INDENT)
            .addType(getType(declaration))
            .build()
        return TextFile(
            path = "${packageName.replace(oldChar = '.', newChar = '/')}/$simple.kt",
            text = spec.toString(),
        )
    }

    private fun getType(declaration: Declaration): TypeSpec = when (declaration) {
        is Declaration.ObjectType -> objects.getType(declaration)
        is Declaration.BaseType -> bases.getType(declaration)
        is Declaration.EnumType -> enums.getType(declaration)
        is Declaration.UnionType -> unions.getType(declaration)
        is Declaration.RoleType -> roles.getType(declaration)
        is Declaration.NamedType -> named.getType(declaration)
    }
}
