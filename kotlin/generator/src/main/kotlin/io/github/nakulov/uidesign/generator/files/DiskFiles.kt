package io.github.nakulov.uidesign.generator.files

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.extension
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isRegularFile
import kotlin.io.path.name
import kotlin.io.path.readText
import kotlin.io.path.writeText

private const val JSON = "json"

internal class DiskFiles(
    private val contracts: Path,
    private val schema: Path,
    private val themes: Path,
    private val output: Path,
    private val testOutput: Path,
) : GeneratorFiles {

    override fun readContracts(): List<TextFile> = readFiles(contracts) { path ->
        path.extension == JSON || path.name == GeneratorFiles.README
    }

    override fun readSchema(): TextFile = TextFile(
        path = schema.fileName
            .toString(),
        text = schema.readText(),
    )

    // Шрифты, символы и палитры темы генератору не нужны: имена ролей — только в `<Роль>.values.json`.
    override fun readThemes(): List<TextFile> = readFiles(themes) { path ->
        path.name
            .endsWith(GeneratorFiles.VALUES_SUFFIX)
    }

    override fun replaceOutput(files: List<TextFile>) {
        replace(output, files)
    }

    override fun replaceTestOutput(files: List<TextFile>) {
        replace(testOutput, files)
    }

    private fun readFiles(root: Path, filePredicate: (Path) -> Boolean): List<TextFile> = Files.walk(root)
        .use { paths ->
            paths.filter { path -> path.isRegularFile() && filePredicate(path) }
                .toList()
                .map { path ->
                    TextFile(
                        path = root.relativize(path)
                            .invariantSeparatorsPathString,
                        text = path.readText(),
                    )
                }
                .sortedBy { file -> file.path }
        }

    private fun replace(root: Path, files: List<TextFile>) {
        root.toFile()
            .deleteRecursively()
        files.forEach { file ->
            val target = root.resolve(file.path)
            target.parent
                .createDirectories()
            target.writeText(file.text)
        }
    }
}
