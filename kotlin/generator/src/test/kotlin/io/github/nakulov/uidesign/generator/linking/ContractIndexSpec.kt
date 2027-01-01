package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class ContractIndexSpec : BehaviorSpec({
    withGivens(
        nameFn = { case -> "ссылка: ${case.arg1}" },
        case(arg1 = INDEX_TEXT_REF, arg2 = makeTextSource()),
        case(arg1 = INDEX_HELPER_REF, arg2 = makeTextColorSource()),
        case(arg1 = INDEX_RICH_REF, arg2 = makeTextRichColorSource()),
        case(arg1 = INDEX_EVENT_REF, arg2 = makeEventSource()),
        case(arg1 = INDEX_OLD_HELPER_REF, arg2 = null),
        case(arg1 = "TextColor", arg2 = null),
        case(arg1 = "Lost", arg2 = null),
    ) { ref, expected ->
        shouldReturnTest(expected) {
            ContractIndex(makeIndexSources()).findSource(ref)
        }
    }
})
