package io.github.nakulov.uidesign.generator.files

internal interface GeneratorFiles {

    fun readContracts(): List<TextFile>

    fun readSchema(): TextFile

    // Файлы `<Роль>.values.json` демо-темы: имена ролей для спеки образцов.
    fun readThemes(): List<TextFile>

    fun replaceOutput(files: List<TextFile>)

    fun replaceTestOutput(files: List<TextFile>)
}
