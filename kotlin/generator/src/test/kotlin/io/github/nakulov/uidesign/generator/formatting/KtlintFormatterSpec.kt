package io.github.nakulov.uidesign.generator.formatting

import io.github.nakulov.kotestkit.TestOptions
import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec
import kotlin.io.path.Path

class KtlintFormatterSpec : BehaviorSpec({
    val formatter = KtlintFormatter(Path(System.getProperty(/* key = */ "generator.editorconfig")))

    withGivens(
        nameFn = { case -> "форматирование: ${case.arg1}" },
        case(
            arg1 = "тело класса начинается с пустой строки",
            arg2 = CLASS_CODE,
            arg3 = CLASS_FORMATTED,
        ),
        case(
            arg1 = "тело enum — без пустой строки",
            arg2 = ENUM_CODE,
            arg3 = ENUM_CODE,
        ),
        case(
            arg1 = "пустое тело остаётся пустым",
            arg2 = EMPTY_BODY_CODE,
            arg3 = EMPTY_BODY_CODE,
        ),
        case(
            arg1 = "два параметра функции — одной строкой",
            arg2 = TWO_PARAMETERS_CODE,
            arg3 = TWO_PARAMETERS_CODE,
        ),
        case(
            arg1 = "три параметра функции — столбиком",
            arg2 = THREE_PARAMETERS_CODE,
            arg3 = THREE_PARAMETERS_FORMATTED,
        ),
        case(
            arg1 = "строка, которая помещается после правки отступа, не переносится",
            arg2 = SHIFTED_CODE,
            arg3 = SHIFTED_FORMATTED,
        ),
        case(
            arg1 = "супертип спеки не переносится",
            arg2 = SPEC_CODE,
            arg3 = SPEC_CODE,
        ),
    ) { _, code, expected ->
        shouldReturnTest(makeKotlinFiles(expected)) {
            formatter.format(makeKotlinFiles(code))
        }
    }

    shouldReturnTest(makeOrderedFiles(), options = TestOptions(name = "порядок и пути файлов не меняются")) {
        formatter.format(makeOrderedFiles())
    }

    shouldThrowWithMessageTest<IllegalStateException>(
        message = BROKEN_CODE_MESSAGE,
        options = TestOptions(name = "неразобранный код — ошибка с путём файла и причиной"),
    ) {
        formatter.format(makeKotlinFiles(BROKEN_CODE))
    }

    shouldThrowWithMessageTest<IllegalArgumentException>(
        message = NO_CONFIG_MESSAGE,
        options = TestOptions(name = "нет файла настроек — ошибка при создании"),
    ) {
        KtlintFormatter(Path(NO_CONFIG_PATH))
    }
})
