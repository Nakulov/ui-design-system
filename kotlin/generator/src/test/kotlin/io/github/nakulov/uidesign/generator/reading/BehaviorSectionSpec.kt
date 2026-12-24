package io.github.nakulov.uidesign.generator.reading

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class BehaviorSectionSpec : BehaviorSpec({
    withGivens(
        nameFn = { case -> "README: ${case.arg1}" },
        case(
            arg1 = "раздел с подразделом — до следующего раздела, без пустых строк по краям",
            arg2 = FULL_README,
            arg3 = BEHAVIOR_TEXT,
        ),
        case(
            arg1 = "раздел последний — до конца файла",
            arg2 = LAST_README,
            arg3 = "Текст.",
        ),
        case(
            arg1 = "раздела нет",
            arg2 = "# Sample\n\n## Почему так\n\nТекст.\n",
            arg3 = null,
        ),
        case(
            arg1 = "раздел пуст",
            arg2 = "# Sample\n\n## Поведение\n\n## Почему так\n\nТекст.\n",
            arg3 = null,
        ),
    ) { _, readme, expected ->
        shouldReturnTest(expected) {
            BehaviorSection().findText(readme)
        }
    }
})
