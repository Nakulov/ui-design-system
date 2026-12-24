package io.github.nakulov.uidesign.generator.files

const val FIXTURE_TEXT = "{}\n"
const val OUTPUT_PATH = "io/example/A.kt"
const val OUTPUT_TEXT = "class A\n"
const val SCHEMA_FILE_NAME = "contract.schema.json"

internal fun makeFixtureContracts(): List<TextFile> {
    return listOf(
        TextFile(path = "core/sample/README.md", text = "# Sample\n"),
        TextFile(path = "core/sample/Sample.json", text = FIXTURE_TEXT),
        TextFile(path = "core/sample/definitions/SampleKind.json", text = FIXTURE_TEXT),
    )
}

internal fun makeFixtureSchema(): TextFile {
    return TextFile(path = SCHEMA_FILE_NAME, text = FIXTURE_TEXT)
}

internal fun makeFixtureThemes(): List<TextFile> {
    return listOf(TextFile(path = "Tint.values.json", text = FIXTURE_TEXT))
}

internal fun makeOutputFiles(): List<TextFile> {
    return listOf(TextFile(path = OUTPUT_PATH, text = OUTPUT_TEXT))
}

fun makeReplacedTree(): Map<String, String> {
    return mapOf(OUTPUT_PATH to OUTPUT_TEXT)
}
