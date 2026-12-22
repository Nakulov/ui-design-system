package io.github.nakulov.uidesign.generator.files

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.extension
import kotlin.io.path.invariantSeparatorsPathString
import kotlin.io.path.isRegularFile
import kotlin.io.path.readText
import kotlin.io.path.writeText

private const val JSON = "json"

internal class DiskFiles(
    private val contracts: Path,
    private val schema: Path,
    private val output: Path,
) : GeneratorFiles {

    override fun readContracts(): List<TextFile> = Files.walk(contracts).use { paths ->
        paths.filter { path -> path.isRegularFile() && path.extension == JSON }
            .toList()
            .map { path ->
                TextFile(
                    path = contracts.relativize(path)
                        .invariantSeparatorsPathString,
                    text = path.readText(),
                )
            }
            .sortedBy { file -> file.path }
    }

    override fun readSchema(): TextFile = TextFile(
        path = schema.fileName
            .toString(),
        text = schema.readText(),
    )

    override fun replaceOutput(files: List<TextFile>) {
        output.toFile()
            .deleteRecursively()
        files.forEach { file ->
            val target = output.resolve(file.path)
            target.parent
                .createDirectories()
            target.writeText(file.text)
        }
    }
}
