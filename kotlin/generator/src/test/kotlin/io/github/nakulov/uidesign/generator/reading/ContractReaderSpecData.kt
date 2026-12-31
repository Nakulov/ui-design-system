package io.github.nakulov.uidesign.generator.reading

import io.github.nakulov.uidesign.generator.files.TextFile
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

const val READER_SPACING_PATH = "foundation/spacing/Spacing.json"
const val READER_KIND_PATH = "foundation/spacing/definitions/SpacingKind.json"
const val READER_ZERO = "zero"
const val READER_ZERO_DESCRIPTION = "Ноль"
const val READER_SPACING_TEXT = """{"name": "Spacing", "type": "integer", "min": 0}"""
const val READER_KIND_TEXT = """{"name": "SpacingKind", "type": "enum",
    "values": [{"name": "$READER_ZERO", "description": "$READER_ZERO_DESCRIPTION"}]}"""
const val READER_RADIUS_PATH = "foundation/corners/CornerRadius.json"
const val READER_RADIUS_SCALE_PATH = "foundation/corners/definitions/CornerRadiusScale.json"
const val READER_RADIUS_TEXT = """{"name": "CornerRadius", "type": "integer", "min": 0}"""
const val READER_RADIUS_SCALE_TEXT = """{"name": "CornerRadiusScale", "type": "enum",
    "values": [{"name": "$READER_ZERO"}]}"""
const val READER_BAD_FILE = "contracts/core/bad/Bad.json"
const val READER_BAD_TEXT = """{"name": "Bad", "type": "tuple", "alias": 1,
    "properties": [{"name": "a", "type": "list", "items": {"type": "int", "size": 1}, "hint": 1,
        "releaseVersions": {"android": {"status": "later", "date": 1}}}],
    "overrides": [{"name": "a", "extra": 1}],
    "values": [{"name": "v", "weight": 1, "releaseVersions": {"desktop": "released"}}],
    "oneOf": [{"name": "b", "type": "integer", "tag": 1, "releaseVersions": {"ios": "never"}}],
    "valueType": {"kind": 1},
    "releaseVersions": {"android": "soon", "web": "released"}}"""
const val READER_STEP_PATH = "foundation/spacing/definitions/steps/SpacingStep.json"
const val READER_STEP_TEXT = """{"name": "SpacingStep", "type": "integer", "min": 0}"""

internal fun makeReaderFiles(): List<TextFile> {
    return listOf(
        TextFile(path = READER_KIND_PATH, text = READER_KIND_TEXT),
        TextFile(path = READER_SPACING_PATH, text = READER_SPACING_TEXT),
        TextFile(path = "foundation/spacing/figma.json", text = "[]"),
        TextFile(path = "foundation/spacing/samples/max.json", text = "[]"),
        TextFile(path = "foundation/spacing/docs/README.md", text = FULL_README),
    )
}

internal fun makeReaderSources(): Checked<List<ContractSource>> {
    val spacing = ContractSource(
        id = "foundation/spacing/Spacing",
        root = Node(
            json = buildJsonObject {
                put(key = Constructs.NAME, value = "Spacing")
                put(key = Constructs.TYPE, value = Constructs.INTEGER)
                put(key = Constructs.MIN, value = 0)
            },
            file = "contracts/$READER_SPACING_PATH",
            place = "",
        ),
        isPublic = true,
        behavior = BEHAVIOR_TEXT,
    )
    val kind = ContractSource(
        id = "foundation/spacing/definitions/SpacingKind",
        root = Node(
            json = buildJsonObject {
                put(key = Constructs.NAME, value = "SpacingKind")
                put(key = Constructs.TYPE, value = Constructs.ENUM)
                putJsonArray(key = Constructs.VALUES) {
                    addJsonObject {
                        put(key = Constructs.NAME, value = READER_ZERO)
                        put(key = Constructs.DESCRIPTION, value = READER_ZERO_DESCRIPTION)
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

internal fun makeCornersFiles(): List<TextFile> {
    return listOf(
        TextFile(path = READER_RADIUS_PATH, text = READER_RADIUS_TEXT),
        TextFile(path = READER_RADIUS_SCALE_PATH, text = READER_RADIUS_SCALE_TEXT),
        TextFile(path = "foundation/corners/docs/README.md", text = FULL_README),
    )
}

internal fun makeCornersSources(): Checked<List<ContractSource>> {
    val radius = ContractSource(
        id = "foundation/corners/CornerRadius",
        root = Node(
            json = buildJsonObject {
                put(key = Constructs.NAME, value = "CornerRadius")
                put(key = Constructs.TYPE, value = Constructs.INTEGER)
                put(key = Constructs.MIN, value = 0)
            },
            file = "contracts/$READER_RADIUS_PATH",
            place = "",
        ),
        isPublic = true,
        behavior = BEHAVIOR_TEXT,
    )
    val scale = ContractSource(
        id = "foundation/corners/definitions/CornerRadiusScale",
        root = Node(
            json = buildJsonObject {
                put(key = Constructs.NAME, value = "CornerRadiusScale")
                put(key = Constructs.TYPE, value = Constructs.ENUM)
                putJsonArray(key = Constructs.VALUES) {
                    addJsonObject {
                        put(key = Constructs.NAME, value = READER_ZERO)
                    }
                }
            },
            file = "contracts/$READER_RADIUS_SCALE_PATH",
            place = "",
        ),
        isPublic = false,
    )
    return Checked(value = listOf(radius, scale), problems = emptyList())
}

internal fun makeNestedFiles(): List<TextFile> {
    return listOf(
        TextFile(path = READER_SPACING_PATH, text = READER_SPACING_TEXT),
        TextFile(path = READER_STEP_PATH, text = READER_STEP_TEXT),
        TextFile(path = "foundation/spacing/samples/steps/max.json", text = "[]"),
    )
}

internal fun makeNestedSources(): Checked<List<ContractSource>> {
    val spacing = makeIntegerSource(
        id = "foundation/spacing/Spacing",
        name = "Spacing",
        file = "contracts/$READER_SPACING_PATH",
        isPublic = true,
    )
    val step = makeIntegerSource(
        id = "foundation/spacing/definitions/steps/SpacingStep",
        name = "SpacingStep",
        file = "contracts/$READER_STEP_PATH",
        isPublic = false,
    )
    return Checked(value = listOf(spacing, step), problems = emptyList())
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
        makeBadProblem(place = "properties[0].items.size", message = "неизвестное поле «size»"),
        makeBadProblem(place = "properties[0].items.type", message = "неизвестное значение «int»"),
        makeBadProblem(place = "properties[0].releaseVersions.android.date", message = "неизвестное поле «date»"),
        makeBadProblem(
            place = "properties[0].releaseVersions.android.status",
            message = "неизвестное значение «later»",
        ),
        makeBadProblem(place = "overrides[0].extra", message = "неизвестное поле «extra»"),
        makeBadProblem(place = "values[0].weight", message = "неизвестное поле «weight»"),
        makeBadProblem(place = "values[0].releaseVersions.desktop", message = "неизвестное поле «desktop»"),
        makeBadProblem(place = "oneOf[0].tag", message = "неизвестное поле «tag»"),
        makeBadProblem(place = "oneOf[0].releaseVersions.ios", message = "неизвестное значение «never»"),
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

private fun makeIntegerSource(
    id: String,
    name: String,
    file: String,
    isPublic: Boolean,
): ContractSource {
    return ContractSource(
        id = id,
        root = Node(
            json = buildJsonObject {
                put(key = Constructs.NAME, value = name)
                put(key = Constructs.TYPE, value = Constructs.INTEGER)
                put(key = Constructs.MIN, value = 0)
            },
            file = file,
            place = "",
        ),
        isPublic = isPublic,
    )
}
