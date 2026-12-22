package io.github.nakulov.uidesign.generator.files

const val FIXTURE_TEXT = "{}\n"
const val OUTPUT_PATH = "io/example/A.kt"
const val OUTPUT_TEXT = "class A\n"

internal fun makeFixtureContracts(): List<TextFile> {
    return listOf(
        TextFile(path = "core/sample/Sample.json", text = FIXTURE_TEXT),
        TextFile(path = "core/sample/definitions/SampleKind.json", text = FIXTURE_TEXT),
    )
}

internal fun makeFixtureSchema(): TextFile {
    return TextFile(path = "contract.schema.json", text = FIXTURE_TEXT)
}

internal fun makeOutputFiles(): List<TextFile> {
    return listOf(TextFile(path = OUTPUT_PATH, text = OUTPUT_TEXT))
}

fun makeReplacedTree(): Map<String, String> {
    return mapOf(OUTPUT_PATH to OUTPUT_TEXT)
}
