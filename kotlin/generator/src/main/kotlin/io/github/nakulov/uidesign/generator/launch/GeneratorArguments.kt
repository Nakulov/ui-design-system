package io.github.nakulov.uidesign.generator.launch

internal data class GeneratorArguments(
    val target: GeneratorTarget,
    val contracts: String,
    val schema: String,
    val themes: String,
    val editorConfig: String,
    val output: String,
    val testOutput: String,
    val basePackage: String,
)
