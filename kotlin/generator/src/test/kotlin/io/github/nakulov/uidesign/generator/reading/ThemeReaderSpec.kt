package io.github.nakulov.uidesign.generator.reading

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class ThemeReaderSpec : BehaviorSpec({
    val reader = ThemeReader()

    shouldReturnTest(makeTintNames(), options = TestOptions(name = "имена ролей — ключи values первого режима")) {
        reader.read(themes = makeTintThemes(), roles = listOf(TINT_ROLE))
    }

    withGivens(
        nameFn = { case -> "нет имён ролей: ${case.arg1}" },
        case(arg1 = "файла нет", arg2 = makeNoThemes()),
        case(arg1 = "не JSON", arg2 = makeBrokenThemes()),
        case(arg1 = "нет modes", arg2 = makeModelessThemes()),
        case(arg1 = "пустой values", arg2 = makeEmptyValuesThemes()),
        case(arg1 = "пустой modes", arg2 = makeEmptyModesThemes()),
    ) { _, themes ->
        shouldReturnTest(makeMissingNames()) {
            reader.read(themes, roles = listOf(TINT_ROLE))
        }
    }
})
