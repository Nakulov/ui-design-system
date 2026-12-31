package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class ContractIndexSpec : BehaviorSpec({
    withGivens(
        nameFn = { case -> "ссылка: ${case.arg2}" },
        case(arg1 = makeTextColorSource(), arg2 = "Text", arg3 = makeTextSource()),
        case(arg1 = makeTextSource(), arg2 = "TextColor", arg3 = makeTextColorSource()),
        case(arg1 = makeTextSource(), arg2 = "TextRichColor", arg3 = makeTextRichColorSource()),
        case(arg1 = makeTextSource(), arg2 = INDEX_HELPER_REF, arg3 = makeTextColorSource()),
        case(arg1 = makeTextSource(), arg2 = INDEX_EVENT_REF, arg3 = makeEventSource()),
        case(arg1 = makeTextSource(), arg2 = INDEX_OLD_HELPER_REF, arg3 = makeTextColorSource()),
        case(arg1 = makeTextSource(), arg2 = "Lost", arg3 = null),
    ) { from, ref, expected ->
        shouldReturnTest(expected) {
            ContractIndex(makeIndexSources()).findSource(from, ref)
        }
    }
})
