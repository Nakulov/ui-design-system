package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class RenderersOutputSpec : BehaviorSpec({
    withGivens(
        nameFn = { case -> "интерфейс отрисовки: ${case.arg1}" },
        case(
            arg1 = "функция на реализацию по имени и Other, Render — ветка на реализацию и else, объект без extends " +
                "не входит",
            arg2 = makeRenderedDeclarations(),
            arg3 = makeComponentRenderersFiles(),
        ),
        case(
            arg1 = "базовая модель без реализаций — только Other, Render только с else",
            arg2 = listOf(makeRenderedBase()),
            arg3 = makeOtherRenderersFiles(),
        ),
        case(
            arg1 = "нет базовой модели — файлов нет",
            arg2 = makeLayoutDeclarations(),
            arg3 = emptyList(),
        ),
    ) { _, declarations, expected ->
        shouldReturnTest(expected) {
            RenderersOutput(basePackage = OUTPUT_PACKAGE, declarations = declarations).makeFiles()
        }
    }
})
