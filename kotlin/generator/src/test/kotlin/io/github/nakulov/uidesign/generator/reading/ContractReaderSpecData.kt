package io.github.nakulov.uidesign.generator.reading

import io.github.nakulov.uidesign.generator.files.TextFile
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

const val READER_SPACING_PATH = "foundation/spacing/Spacing.json"
const val READER_KIND_PATH = "foundation/spacing/definitions/SpacingKind.json"
const val READER_SPACING_TEXT = """{"name": "Spacing", "type": "integer", "min": 0}"""
const val READER_KIND_TEXT =
    """{"name": "SpacingKind", "type": "enum", "values": [{"name": "zero", "description": "Ноль"}]}"""
const val READER_BAD_FILE = "contracts/core/bad/Bad.json"
const val READER_BAD_TEXT = """{"name": "Bad", "type": "tuple", "alias": 1,
    "properties": [{"name": "a", "type": "list", "items": {"type": "int"}, "hint": 1}],
    "oneOf": [{"name": "b", "type": "integer", "tag": 1}],
    "valueType": {"kind": 1},
    "releaseVersions": {"android": "soon", "web": "released"}}"""

internal fun makeReaderFiles(): List<TextFile> {
    return listOf(
        TextFile(path = READER_KIND_PATH, text = READER_KIND_TEXT),
        TextFile(path = READER_SPACING_PATH, text = READER_SPACING_TEXT),
        TextFile(path = "foundation/spacing/figma.json", text = "[]"),
        TextFile(path = "foundation/spacing/samples/max.json", text = "[]"),
        TextFile(path = "foundation/spacing/README.md", text = "# Spacing"),
    )
}

internal fun makeReaderSources(): Checked<List<ContractSource>> {
    val spacing = ContractSource(
        id = "foundation/spacing/Spacing",
        root = Node(
            json = buildJsonObject {
                put(key = Constructs.NAME, value = "Spacing")
                put(key = Constructs.TYPE, value = "integer")
                put(key = "min", value = 0)
            },
            file = "contracts/$READER_SPACING_PATH",
            place = "",
        ),
        isPublic = true,
    )
    val kind = ContractSource(
        id = "foundation/spacing/SpacingKind",
        root = Node(
            json = buildJsonObject {
                put(key = Constructs.NAME, value = "SpacingKind")
                put(key = Constructs.TYPE, value = "enum")
                putJsonArray(key = "values") {
                    addJsonObject {
                        put(key = Constructs.NAME, value = "zero")
                        put(key = "description", value = "Ноль")
                    }
                }
            },
            file = "contracts/$READER_KIND_PATH",
            place = "",
        ),
        isPublic = false,
    )
    return Checked(value = listOf(spacing, kind), problems = emptyList())
}

internal fun makeBadFiles(): List<TextFile> {
    return listOf(
        TextFile(path = "core/bad/Bad.json", text = READER_BAD_TEXT),
        TextFile(path = "core/broken/Broken.json", text = "[]"),
    )
}

internal fun makeBadSources(): Checked<List<ContractSource>> {
    return Checked(value = emptyList(), problems = makeBadProblems())
}

private fun makeBadProblems(): List<Problem> {
    return listOf(
        makeBadProblem(place = "alias", message = "неизвестное поле «alias»"),
        makeBadProblem(place = "type", message = "неизвестное значение «tuple»"),
        makeBadProblem(place = "properties[0].hint", message = "неизвестное поле «hint»"),
        makeBadProblem(place = "properties[0].type", message = "неизвестное значение «list»"),
        makeBadProblem(place = "properties[0].items.type", message = "неизвестное значение «int»"),
        makeBadProblem(place = "oneOf[0].tag", message = "неизвестное поле «tag»"),
        makeBadProblem(place = "valueType.kind", message = "неизвестное поле «kind»"),
        makeBadProblem(place = "releaseVersions.web", message = "неизвестное поле «web»"),
        makeBadProblem(place = "releaseVersions.android", message = "неизвестное значение «soon»"),
        Problem(
            file = "contracts/core/broken/Broken.json",
            place = "",
            message = "не JSON-объект",
        ),
    )
}

private fun makeBadProblem(place: String, message: String): Problem {
    return Problem(
        file = READER_BAD_FILE,
        place = place,
        message = message,
    )
}
