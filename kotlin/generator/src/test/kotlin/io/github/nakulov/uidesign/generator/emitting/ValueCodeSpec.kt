package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.withGivens
import io.github.nakulov.uidesign.generator.reading.Constructs
import io.kotest.core.spec.style.BehaviorSpec
import kotlinx.serialization.json.JsonPrimitive

class ValueCodeSpec : BehaviorSpec({
    val names = KotlinNames(OUTPUT_PACKAGE)
    val code = ValueCode(names, TypeNames(names))

    withGivens(
        nameFn = { case -> "код значения: ${case.arg1}" },
        case(
            arg1 = "строка",
            arg2 = makeLiteral(Constructs.STRING, JsonPrimitive(value = "Привет")),
            arg3 = "\"Привет\"",
        ),
        case(
            arg1 = "целое",
            arg2 = makeLiteral(Constructs.INTEGER, JsonPrimitive(value = 8)),
            arg3 = "8",
        ),
        case(
            arg1 = "дробное",
            arg2 = makeLiteral(Constructs.FLOAT, JsonPrimitive(value = 1.5)),
            arg3 = "1.5f",
        ),
        case(
            arg1 = "дробное без дроби",
            arg2 = makeLiteral(Constructs.FLOAT, JsonPrimitive(value = 0)),
            arg3 = "0f",
        ),
        case(
            arg1 = "логическое",
            arg2 = makeLiteral(Constructs.BOOLEAN, JsonPrimitive(value = true)),
            arg3 = "true",
        ),
        case(
            arg1 = "цвет с прозрачностью",
            arg2 = makeLiteral(Constructs.COLOR, JsonPrimitive(value = TRANSLUCENT_COLOR)),
            arg3 = TRANSLUCENT_CODE,
        ),
        case(
            arg1 = "цвет без прозрачности",
            arg2 = makeLiteral(Constructs.COLOR, JsonPrimitive(value = "#C9A227")),
            arg3 = OPAQUE_CODE,
        ),
        case(
            arg1 = "значение шкалы",
            arg2 = makeSpacingZero(),
            arg3 = "io.github.nakulov.uidesign.foundation.spacing.Spacing.Zero",
        ),
        case(
            arg1 = "вариант с полем",
            arg2 = makePaddingValue(),
            arg3 = PADDING_CODE,
        ),
        case(
            arg1 = "вариант с булевым полем — имя с is",
            arg2 = makeClippedValue(),
            arg3 = CLIPPED_CODE,
        ),
        case(
            arg1 = "вариант с тремя полями — столбиком",
            arg2 = makeOutlinedValue(),
            arg3 = OUTLINED_CODE,
        ),
        case(
            arg1 = "вызов длиннее строки — столбиком, вложенный помещается",
            arg2 = makeShadowValue(),
            arg3 = SHADOW_CODE,
        ),
        case(
            arg1 = "вариант без переданных полей",
            arg2 = makePlainValue(),
            arg3 = PLAIN_CODE,
        ),
    ) { _, value, expected ->
        shouldReturnTest(makeCode(expected)) {
            code.getCode(value)
        }
    }
})
