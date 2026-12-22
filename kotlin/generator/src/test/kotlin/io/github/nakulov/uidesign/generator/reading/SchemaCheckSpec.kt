package io.github.nakulov.uidesign.generator.reading

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.withGivens
import io.github.nakulov.uidesign.generator.files.TextFile
import io.kotest.core.spec.style.BehaviorSpec

class SchemaCheckSpec : BehaviorSpec({
    withGivens(
        nameFn = { case -> "схема: ${case.arg1}" },
        case(
            arg1 = "разделы совпадают",
            arg2 = SCHEMA_KNOWN_TEXT,
            arg3 = emptyList<Problem>(),
        ),
        case(
            arg1 = "новый ключ и новый вид",
            arg2 = SCHEMA_NEW_TEXT,
            arg3 = makeNewSchemaProblems(),
        ),
        case(
            arg1 = "раздела нет",
            arg2 = SCHEMA_NO_SECTION_TEXT,
            arg3 = makeNoSectionProblems(),
        ),
        case(
            arg1 = "не JSON",
            arg2 = SCHEMA_BROKEN_TEXT,
            arg3 = makeBrokenSchemaProblems(),
        ),
    ) { _, text, expected ->
        shouldReturnTest(expected) {
            SchemaCheck(makeSchemaSections()).findProblems(TextFile(path = SCHEMA_PATH, text = text))
        }
    }
})
