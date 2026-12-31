package io.github.nakulov.uidesign.generator.reading

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class ContractSourceSpec : BehaviorSpec({
    withGivens(
        nameFn = { case -> "сущность: ${case.arg1}" },
        case(arg1 = SOURCE_PUBLIC_ID, arg2 = SOURCE_ENTITY),
        case(arg1 = SOURCE_HELPER_ID, arg2 = SOURCE_ENTITY),
        case(arg1 = SOURCE_NESTED_ID, arg2 = SOURCE_ENTITY),
    ) { id, expected ->
        shouldReturnTest(expected) {
            makeSource(id).entity
        }
    }

    withGivens(
        nameFn = { case -> "каталог: ${case.arg1}" },
        case(arg1 = SOURCE_PUBLIC_ID, arg2 = SOURCE_ENTITY),
        case(arg1 = SOURCE_HELPER_ID, arg2 = SOURCE_DEFINITIONS),
        case(arg1 = SOURCE_NESTED_ID, arg2 = SOURCE_NESTED_DEFINITIONS),
    ) { id, expected ->
        shouldReturnTest(expected) {
            makeSource(id).directory
        }
    }

    withGivens(
        nameFn = { case -> "имя: ${case.arg1}" },
        case(arg1 = SOURCE_PUBLIC_ID, arg2 = "Text"),
        case(arg1 = SOURCE_HELPER_ID, arg2 = "TextColor"),
        case(arg1 = SOURCE_NESTED_ID, arg2 = "TextRichColor"),
    ) { id, expected ->
        shouldReturnTest(expected) {
            makeSource(id).name
        }
    }
})
