package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class RenderersSpecOutputSpec : BehaviorSpec({
    withGivens(
        nameFn = { case -> "спека Render: ${case.arg1}" },
        case(
            arg1 = "тестовая роль, мост с функцией на реализацию, случай на образец реализации и компонент продукта " +
                "по первому образцу; реализация без образцов — только в мосте; образец объекта без extends не входит",
            arg2 = makeSpecDeclarations(),
            arg3 = makeSpecContractPaths(),
            arg4 = makeRenderSpecFiles(),
        ),
        case(
            arg1 = "нет базовой модели — файлов нет",
            arg2 = makeLayoutDeclarations(),
            arg3 = makeLayoutContractPaths(),
            arg4 = emptyList(),
        ),
        case(
            arg1 = "базовая модель без реализаций и образцов — мост с Other, спека без случаев",
            arg2 = listOf(makeRenderedBase()),
            arg3 = makeBaseContractPaths(),
            arg4 = makeOtherSpecFiles(),
        ),
    ) { _, declarations, contractPaths, expected ->
        shouldReturnTest(expected) {
            RenderersSpecOutput(
                basePackage = OUTPUT_PACKAGE,
                declarations = declarations,
                roleNames = makeSampleRoleNames(),
                contractPaths = contractPaths,
            ).makeFiles()
        }
    }
})
