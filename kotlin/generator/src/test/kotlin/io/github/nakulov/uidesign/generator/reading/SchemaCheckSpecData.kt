package io.github.nakulov.uidesign.generator.reading

const val SCHEMA_PATH = "schemas/contract.schema.json"
const val SCHEMA_ROOT_POINTER = "/properties"
const val SCHEMA_KIND_POINTER = "/properties/type/anyOf/0/enum"
const val SCHEMA_KNOWN_TEXT = """{"properties": {"name": {}, "type": {"anyOf": [{"enum": ["object", "enum"]}]}}}"""
const val SCHEMA_NEW_TEXT =
    """{"properties": {"name": {}, "alias": {}, "type": {"anyOf": [{"enum": ["object", "enum", "tuple"]}]}}}"""
const val SCHEMA_NO_SECTION_TEXT = """{"properties": {"name": {}, "type": {}}}"""
const val SCHEMA_BROKEN_TEXT = "{"

fun makeSchemaSections(): Map<String, Set<String>> {
    return mapOf(
        SCHEMA_ROOT_POINTER to setOf("name", "type"),
        SCHEMA_KIND_POINTER to setOf("object", "enum"),
    )
}

internal fun makeNewSchemaProblems(): List<Problem> {
    return listOf(
        makeSchemaProblem(place = SCHEMA_ROOT_POINTER, message = "генератор не знает «alias»"),
        makeSchemaProblem(place = SCHEMA_KIND_POINTER, message = "генератор не знает «tuple»"),
    )
}

internal fun makeNoSectionProblems(): List<Problem> {
    return listOf(makeSchemaProblem(place = SCHEMA_KIND_POINTER, message = "в схеме нет раздела"))
}

internal fun makeBrokenSchemaProblems(): List<Problem> {
    return listOf(makeSchemaProblem(place = "", message = "схема — не JSON"))
}

private fun makeSchemaProblem(place: String, message: String): Problem {
    return Problem(
        file = SCHEMA_PATH,
        place = place,
        message = message,
    )
}
