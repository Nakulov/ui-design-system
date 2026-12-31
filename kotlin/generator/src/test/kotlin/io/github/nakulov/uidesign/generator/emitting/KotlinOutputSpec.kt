package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class KotlinOutputSpec : BehaviorSpec({
    withGivens(
        nameFn = { case -> "вывод: ${case.arg1}" },
        case(
            arg1 = "именованный тип с границей",
            arg2 = listOf(makeCountDeclaration()),
            arg3 = listOf(makeEntryFile(), makeCountFile()),
        ),
        case(
            arg1 = "граница больше двух — константа над классом, ноль — в условии",
            arg2 = listOf(makePercentDeclaration()),
            arg3 = listOf(makeEntryFile(), makePercentFile()),
        ),
        case(
            arg1 = "границы −1 и 2 — в условии, 3 и дробная у необязательного поля — константы",
            arg2 = listOf(makeGridDeclaration()),
            arg3 = listOf(makeEntryFile(), makeGridFile()),
        ),
        case(
            arg1 = "границы одноимённых полей вариантов — константы с именем варианта",
            arg2 = listOf(makePeriodDeclaration()),
            arg3 = listOf(
                makeEntryFile(),
                makePeriodFile(),
                makePeriodSerializerFile(),
            ),
        ),
        case(
            arg1 = "перечисление",
            arg2 = listOf(makeSizingDeclaration()),
            arg3 = listOf(makeEntryFile(), makeSizingFile()),
        ),
        case(
            arg1 = "шкала с общей величиной",
            arg2 = listOf(makeSpacingDeclaration()),
            arg3 = listOf(
                makeEntryFile(),
                makeSpacingFile(),
                makeSpacingSerializerFile(),
            ),
        ),
        case(
            arg1 = "вариант-объект без полей",
            arg2 = listOf(makeMarkDeclaration()),
            arg3 = listOf(
                makeEntryFile(),
                makeMarkFile(),
                makeMarkSerializerFile(),
            ),
        ),
        case(
            arg1 = "oneOf из definitions/ — пакет и serial name по каталогу файла с подпапкой",
            arg2 = listOf(makeDefinitionMarkDeclaration()),
            arg3 = listOf(
                makeEntryFile(),
                makeDefinitionMarkFile(),
                makeDefinitionMarkSerializerFile(),
            ),
        ),
        case(
            arg1 = "роль с custom",
            arg2 = listOf(makeTintDeclaration()),
            arg3 = listOf(
                makeEntryFile(),
                makeTintFile(),
                makeTintCustomFile(),
                makeTintRegistrationFile(),
                makeTintSerializerFile(),
            ),
        ),
        case(
            arg1 = "роль без custom — без файла custom и без CustomRole в регистрации",
            arg2 = listOf(makeShadeDeclaration()),
            arg3 = listOf(makeEntryFile()) + makeShadeFiles(),
        ),
        case(
            arg1 = "реализация базовой модели",
            arg2 = listOf(makeBoxDeclaration()),
            arg3 = listOf(makeBoxEntryFile(), makeBoxFile()),
        ),
        case(
            arg1 = "базовая модель",
            arg2 = listOf(makeComponentDeclaration()),
            arg3 = listOf(
                makeEntryFile(),
                makeComponentFile(),
                makeComponentRegistrationFile(),
                makeComponentSerializerFile(),
            ),
        ),
        case(
            arg1 = "перечисление с величиной",
            arg2 = listOf(makeWeightDeclaration()),
            arg3 = listOf(makeEntryFile(), makeWeightFile()),
        ),
        case(
            arg1 = "булево поле по умолчанию равно соседнему — имя соседнего с is",
            arg2 = listOf(makeSlotDeclaration()),
            arg3 = listOf(makeEntryFile(), makeSlotFile()),
        ),
        case(
            arg1 = "булев вариант-значение — isValue в классе и в сериализаторе",
            arg2 = listOf(makeToggleDeclaration()),
            arg3 = listOf(
                makeEntryFile(),
                makeToggleFile(),
                makeToggleSerializerFile(),
            ),
        ),
        case(
            arg1 = "объект без полей",
            arg2 = listOf(makeDividerDeclaration()),
            arg3 = listOf(makeEntryFile(), makeDividerFile()),
        ),
        case(
            arg1 = "обобщённый объект с коллекциями",
            arg2 = listOf(makeFeedDeclaration()),
            arg3 = listOf(makeEntryFile(), makeFeedFile()),
        ),
        case(
            arg1 = "вариант-значение и поле, суженное до него",
            arg2 = listOf(makeSizeDeclaration(), makeFrameDeclaration()),
            arg3 = listOf(makeEntryFile()) + makeFrameFiles(),
        ),
        case(
            arg1 = "открытый oneOf — интерфейс с общими полями и файл на интерфейс варианта, без сериализатора",
            arg2 = listOf(makeGestureDeclaration()),
            arg3 = listOf(
                makeEntryFile(),
                makeGestureFile(),
                makeGestureHoldFile(),
                makeGestureTapFile(),
            ),
        ),
        case(
            arg1 = "набор открытого oneOf — sealed-наследник с вариантами-наследниками, пустой набор — без вариантов",
            arg2 = listOf(makeTileGestureDeclaration(), makeDotGestureDeclaration()),
            arg3 = listOf(
                makeEntryFile(),
                makeDotGestureFile(),
                makeDotGestureSerializerFile(),
                makeTileGestureFile(),
                makeTileGestureSerializerFile(),
            ),
        ),
        case(
            arg1 = "взаимодействие — вариант на событие набора, value по results",
            arg2 = listOf(makeTileInteractionDeclaration()),
            arg3 = listOf(makeEntryFile(), makeTileInteractionFile()),
        ),
        case(
            arg1 = "взаимодействие с булевым результатом — isValue",
            arg2 = listOf(makeSwitchInteractionDeclaration()),
            arg3 = listOf(makeEntryFile(), makeSwitchInteractionFile()),
        ),
        case(
            arg1 = "документация — аннотация типа и поля, текст в ней совпадает с исходным, длинный — по частям",
            arg2 = listOf(makeNoteDeclaration()),
            arg3 = listOf(makeEntryFile(), makeNoteFile()),
        ),
        case(
            arg1 = "описание на пороге длины части и слово длиннее части — текст не теряется",
            arg2 = listOf(makeCaptionDeclaration()),
            arg3 = listOf(makeEntryFile(), makeCaptionFile()),
        ),
        case(
            arg1 = "описание — аннотация варианта oneOf, варианта открытого oneOf и значения перечисления",
            arg2 = listOf(makeShapeDeclaration(), makeSignalDeclaration(), makeSideDeclaration()),
            arg3 = listOf(
                makeEntryFile(),
                makeShapeFile(),
                makeShapeSerializerFile(),
                makeSideFile(),
                makeSignalFile(),
                makeSignalRoundFile(),
            ),
        ),
        case(
            arg1 = "файлы — по пути, не по порядку описаний",
            arg2 = listOf(makeSpacingDeclaration(), makeCountDeclaration()),
            arg3 = listOf(
                makeEntryFile(),
                makeCountFile(),
                makeSpacingFile(),
                makeSpacingSerializerFile(),
            ),
        ),
    ) { _, declarations, expected ->
        shouldReturnTest(expected) {
            KotlinOutput(basePackage = OUTPUT_PACKAGE, declarations = declarations).makeFiles()
        }
    }
})
