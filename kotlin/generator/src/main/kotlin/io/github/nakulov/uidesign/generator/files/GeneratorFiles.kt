package io.github.nakulov.uidesign.generator.files

internal interface GeneratorFiles {

    fun readContracts(): List<TextFile>

    fun readSchema(): TextFile

    fun replaceOutput(files: List<TextFile>)
}
