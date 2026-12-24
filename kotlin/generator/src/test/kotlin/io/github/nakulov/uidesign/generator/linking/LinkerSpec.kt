package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.withGivens
import io.github.nakulov.uidesign.generator.reading.Checked
import io.github.nakulov.uidesign.generator.reading.Problem
import io.kotest.core.spec.style.BehaviorSpec

class LinkerSpec : BehaviorSpec({
    withGivens(
        nameFn = { case -> "контракты: ${case.arg1}" },
        case(
            arg1 = "шкала с общей величиной — один sealed interface, шкала и custom без своих классов",
            arg2 = makeSpacingSources(),
            arg3 = Checked(value = makeSpacingDeclarations(), problems = emptyList<Problem>()),
        ),
        case(
            arg1 = "компонент: уточнение с одним вариантом, обобщённый объект, класс варианта",
            arg2 = makeComponentSources(),
            arg3 = Checked(value = makeComponentDeclarations(), problems = emptyList()),
        ),
        case(
            arg1 = "битые ссылки — ошибки с местом, описаний нет",
            arg2 = makeBrokenSources(),
            arg3 = Checked(value = emptyList<Declaration>(), problems = makeBrokenProblems()),
        ),
        case(
            arg1 = "willNotBeReleased — контракт, свойство, значение enum и элемент oneOf пропущены",
            arg2 = makeSkippedSources(),
            arg3 = Checked(value = makeSkippedDeclarations(), problems = emptyList()),
        ),
        case(
            arg1 = "роль, именованный тип, массив, копия полей, класс варианта, поле базовой модели без уточнения",
            arg2 = makeToneSources(),
            arg3 = Checked(value = makeToneDeclarations(), problems = emptyList()),
        ),
        case(
            arg1 = "открытый oneOf — интерфейсы, набор реализации по variants уточнения, пустой набор, " +
                "взаимодействие с value по results и без",
            arg2 = makeGestureSources(),
            arg3 = Checked(value = makeGestureDeclarations(), problems = emptyList()),
        ),
        case(
            arg1 = "документация — у типа из контракта, у поля из свойства, у поля базовой модели из неё",
            arg2 = makeDocumentedSources(),
            arg3 = Checked(value = makeDocumentedDeclarations(), problems = emptyList()),
        ),
    ) { _, sources, expected ->
        shouldReturnTest(expected) {
            Linker().makeDeclarations(sources)
        }
    }

    withGivens(
        nameFn = { case -> "остановка: ${case.arg1}" },
        case(arg1 = NO_VALUE_MESSAGE, arg2 = makeValuelessSources()),
        case(arg1 = NO_DESCRIPTION_MESSAGE, arg2 = makeUndescribedSources()),
    ) { message, sources ->
        shouldThrowWithMessageTest<IllegalStateException>(message = message) {
            Linker().makeDeclarations(sources)
        }
    }
})
