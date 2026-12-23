package io.github.nakulov.uidesign.generator.launch

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class ArgumentReaderSpec : BehaviorSpec({
    val reader = ArgumentReader()

    withGivens(
        nameFn = { case -> "аргументы: ${case.arg1}" },
        case(
            arg1 = "модели",
            arg2 = makeModelsArgs(),
            arg3 = makeModelsArguments(),
        ),
        case(
            arg1 = "интерфейс отрисовки",
            arg2 = makeRenderersArgs(),
            arg3 = makeRenderersArguments(),
        ),
        case(
            arg1 = "имена в другом порядке",
            arg2 = makeReorderedArgs(),
            arg3 = makeModelsArguments(),
        ),
        case(
            arg1 = "неизвестная цель",
            arg2 = makeUnknownTargetArgs(),
            arg3 = null,
        ),
        case(
            arg1 = "имя без --",
            arg2 = makeNoPrefixArgs(),
            arg3 = null,
        ),
        case(
            arg1 = "у последнего имени нет значения",
            arg2 = makeNoValueArgs(),
            arg3 = null,
        ),
        case(
            arg1 = "имя дважды",
            arg2 = makeRepeatedArgs(),
            arg3 = null,
        ),
        case(
            arg1 = "незнакомое имя вместо нужного",
            arg2 = makeUnknownNameArgs(),
            arg3 = null,
        ),
        case(
            arg1 = "аргументов нет",
            arg2 = emptyList(),
            arg3 = null,
        ),
        case(
            arg1 = "нет --package",
            arg2 = makeNoPackageArgs(),
            arg3 = null,
        ),
    ) { _, args, expected ->
        shouldReturnTest(expected) {
            reader.read(args)
        }
    }
})
