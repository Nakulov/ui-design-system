package io.github.nakulov.uidesign.generator.reading

import io.github.nakulov.uidesign.generator.files.GeneratorFiles
import io.github.nakulov.uidesign.generator.files.TextFile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject

private const val THEME_FOLDER = "themes/default/"
private const val MODES = "modes"
private const val MISSING_NAMES = "нет имён ролей: ожидается modes[0].values"

// Имена ролей демо-темы для спеки образцов: ключи `values` первого режима `themes/default/<Роль>.values.json`
// (docs/project/architecture/README.md). Величины не читаются: образцы проверяют только имена.
internal class ThemeReader {

    fun read(themes: List<TextFile>, roles: List<String>): Checked<Map<String, List<String>>> {
        val files = themes.associateBy { file -> file.path }
        val found = roles.associateWith { role ->
            files["$role${GeneratorFiles.VALUES_SUFFIX}"]?.let { file -> findNames(file) }
        }
        val problems = found.filterValues { names -> names == null }
            .keys
            .map { role ->
                Problem(
                    file = "$THEME_FOLDER$role${GeneratorFiles.VALUES_SUFFIX}",
                    place = "",
                    message = MISSING_NAMES,
                )
            }
        val names = found.mapNotNull { (role, names) -> names?.let { list -> role to list } }
            .toMap()
        return Checked(value = names, problems = problems)
    }

    // Не JSON, нет `modes` или имён в `values` первого режима — null: роль без имён спеку образцов не собирает.
    private fun findNames(file: TextFile): List<String>? {
        val root = runCatching { Json.parseToJsonElement(file.text) }
            .getOrNull() as? JsonObject
        val mode = (root?.get(MODES) as? JsonArray)?.firstOrNull() as? JsonObject
        return (mode?.get(Constructs.VALUES) as? JsonObject)?.keys
            ?.toList()
            ?.takeIf { names -> names.isNotEmpty() }
    }
}
