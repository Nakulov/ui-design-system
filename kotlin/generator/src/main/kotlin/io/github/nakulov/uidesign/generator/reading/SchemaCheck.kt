package io.github.nakulov.uidesign.generator.reading

import io.github.nakulov.uidesign.generator.files.TextFile
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

private const val NOT_JSON = "схема — не JSON"
private const val MISSING = "в схеме нет раздела"

// Сверяет разделы схемы контракта с конструкциями генератора: новое в формате — ошибка, а не молчаливый пропуск.
internal class SchemaCheck(
    private val sections: Map<String, Set<String>>,
) {

    fun findProblems(schema: TextFile): List<Problem> {
        val json = runCatching { Json.parseToJsonElement(schema.text) }
            .getOrNull()
            ?: return listOf(
                Problem(
                    file = schema.path,
                    place = "",
                    message = NOT_JSON,
                ),
            )
        return sections.flatMap { (pointer, known) ->
            findSectionProblems(
                json = json,
                file = schema.path,
                pointer = pointer,
                known = known,
            )
        }
    }

    private fun findSectionProblems(
        json: JsonElement,
        file: String,
        pointer: String,
        known: Set<String>,
    ): List<Problem> {
        val names = findNames(findSection(json, pointer))
            ?: return listOf(
                Problem(
                    file = file,
                    place = pointer,
                    message = MISSING,
                ),
            )
        return (names - known).map { name ->
            Problem(
                file = file,
                place = pointer,
                message = "генератор не знает «$name»",
            )
        }
    }

    private fun findSection(json: JsonElement, pointer: String): JsonElement? = pointer.split('/')
        .drop(n = 1)
        .fold<String, JsonElement?>(initial = json) { node, segment ->
            when (node) {
                is JsonObject -> node[segment]
                is JsonArray -> segment.toIntOrNull()?.let { index -> node.getOrNull(index) }
                else -> null
            }
        }

    private fun findNames(section: JsonElement?): Set<String>? = when (section) {
        is JsonObject -> section.keys

        is JsonArray -> section.mapNotNull { item -> (item as? JsonPrimitive)?.content }
            .toSet()

        else -> null
    }
}
