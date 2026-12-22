package io.github.nakulov.uidesign.generator.reading

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class ContractReaderSpec : BehaviorSpec({
    withGivens(
        nameFn = { case -> "файлы: ${case.arg1}" },
        case(
            arg1 = "контракт, определение, служебные файлы и образцы",
            arg2 = makeReaderFiles(),
            arg3 = makeReaderSources(),
        ),
        case(
            arg1 = "неизвестные поля, виды и статусы, файл не объект — только ошибки",
            arg2 = makeBadFiles(),
            arg3 = makeBadSources(),
        ),
    ) { _, files, expected ->
        shouldReturnTest(expected) {
            ContractReader().read(files)
        }
    }
})
