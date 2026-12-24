package io.github.nakulov.uidesign.generator.files

internal interface GeneratorFiles {

    companion object {

        const val VALUES_SUFFIX = ".values.json"
        const val README = "README.md"
    }

    // Файлы JSON папки контрактов и README сущностей: из них генератор берёт раздел «Поведение».
    fun readContracts(): List<TextFile>

    fun readSchema(): TextFile

    // Файлы `<Роль>.values.json` демо-темы: имена ролей для спеки образцов.
    fun readThemes(): List<TextFile>

    fun replaceOutput(files: List<TextFile>)

    fun replaceTestOutput(files: List<TextFile>)
}
