package io.github.nakulov.uidesign.generator.reading

import io.github.nakulov.uidesign.generator.files.TextFile

const val TINT_ROLE = "Tint"
const val TINT_VALUES_PATH = "Tint.values.json"
const val TINT_VALUES =
    """{"modes": [{"name": "light", "values": {"warm": "#FF0000", "cold": "#0000FF"}}, {"name": "dark", "values": {}}]}"""
const val BROKEN_VALUES = "{"
const val MODELESS_VALUES = """{"values": {"warm": "#FF0000"}}"""

internal fun makeTintThemes(): List<TextFile> {
    return listOf(TextFile(path = TINT_VALUES_PATH, text = TINT_VALUES))
}

internal fun makeNoThemes(): List<TextFile> {
    return emptyList()
}

internal fun makeBrokenThemes(): List<TextFile> {
    return listOf(TextFile(path = TINT_VALUES_PATH, text = BROKEN_VALUES))
}

internal fun makeModelessThemes(): List<TextFile> {
    return listOf(TextFile(path = TINT_VALUES_PATH, text = MODELESS_VALUES))
}

internal fun makeTintNames(): Checked<Map<String, List<String>>> {
    return Checked(value = mapOf(TINT_ROLE to listOf("warm", "cold")), problems = emptyList())
}

internal fun makeMissingNames(): Checked<Map<String, List<String>>> {
    return Checked(
        value = emptyMap(),
        problems = listOf(
            Problem(
                file = "themes/default/Tint.values.json",
                place = "",
                message = "нет имён ролей: ожидается modes[0].values",
            ),
        ),
    )
}
