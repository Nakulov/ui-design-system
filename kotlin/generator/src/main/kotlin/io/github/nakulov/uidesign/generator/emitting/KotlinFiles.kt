package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.FileSpec
import io.github.nakulov.uidesign.generator.files.TextFile

private const val COMMENT = "Сгенерировано из contracts/: не править."
private const val INDENT = "    "

// Файл вывода: комментарий «не править», импорты без kotlin.*, отступ 4 пробела; путь — пакет папками.
internal class KotlinFiles {

    fun makeSpec(packageName: String, simple: String): FileSpec.Builder = FileSpec.builder(packageName, simple)
        .addFileComment(COMMENT)
        .addKotlinDefaultImports(includeJvm = false, includeJs = false)
        .indent(INDENT)

    fun toTextFile(spec: FileSpec): TextFile = TextFile(
        path = "${spec.packageName.replace(oldChar = '.', newChar = '/')}/${spec.name}.kt",
        text = spec.toString(),
    )
}
