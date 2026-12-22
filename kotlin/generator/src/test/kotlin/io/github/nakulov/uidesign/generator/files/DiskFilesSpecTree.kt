package io.github.nakulov.uidesign.generator.files

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isRegularFile
import kotlin.io.path.readText
import kotlin.io.path.writeText

private const val FIXTURES_PROPERTY = "generator.fixtures"

// Исключение KT-TEST-6: DiskFiles — адаптер файловой системы, диск за интерфейсом не спрятать; его проверяют на
// настоящих папках — данных src/test/fixtures и временной папке Kotest, а дерево вывода переводится в «путь → текст».
internal fun makeDiskFiles(output: Path, testOutput: Path): DiskFiles {
    val input = Path(System.getProperty(FIXTURES_PROPERTY)).resolve(/* other = */ "input")
    return DiskFiles(
        contracts = input.resolve(/* other = */ "contracts"),
        schema = input.resolve(/* other = */ SCHEMA_FILE_NAME),
        themes = input.resolve(/* other = */ "themes/default"),
        output = output,
        testOutput = testOutput,
    )
}

internal fun writeStaleFile(output: Path) {
    val stale = output.resolve(/* other = */ "old/Stale.kt")
    stale.parent
        .createDirectories()
    stale.writeText(text = "stale")
}

internal fun readTree(root: Path): Map<String, String> = Files.walk(root).use { paths ->
    paths.filter { path -> path.isRegularFile() }
        .toList()
        .associate { path ->
            root.relativize(path)
                .invariantSeparatorsPathString to path.readText()
        }
}
