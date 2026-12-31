package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.withGivens
import io.kotest.core.spec.style.BehaviorSpec

class RequireCodeSpec : BehaviorSpec({
    val names = KotlinNames(OUTPUT_PACKAGE)
    val types = TypeNames(names)
    val code = RequireCode(
        declarations = makeOrderDeclarations(),
        types,
        BoundCode(types, ValueCode(names, types)),
    )

    withGivens(
        nameFn = { case -> "require: ${case.arg1}" },
        case(
            arg1 = "min у целого",
            arg2 = makeMinFields(),
            arg3 = MIN_CODE,
        ),
        case(
            arg1 = "дробная граница — константой",
            arg2 = makeFractionMinFields(),
            arg3 = FRACTION_MIN_CODE,
        ),
        case(
            arg1 = "exclusiveMin и max у необязательного дробного",
            arg2 = makeFractionFields(),
            arg3 = FRACTION_CODE,
        ),
        case(
            arg1 = "notLessThan между числами",
            arg2 = makePrimitiveOrderFields(),
            arg3 = PRIMITIVE_ORDER_CODE,
        ),
        case(
            arg1 = "notLessThan между шкалами с величинами",
            arg2 = makeSharedOrderFields(),
            arg3 = SHARED_ORDER_CODE,
        ),
        case(
            arg1 = "notLessThan между oneOf с числовым вариантом",
            arg2 = makeVariantOrderFields(),
            arg3 = VARIANT_ORDER_CODE,
        ),
        case(
            arg1 = "notLessThan между именованными типами",
            arg2 = makeNamedOrderFields(),
            arg3 = NAMED_ORDER_CODE,
        ),
        case(
            arg1 = "notLessThan у необязательного числа",
            arg2 = makeOptionalOrderFields(),
            arg3 = OPTIONAL_ORDER_CODE,
        ),
        case(
            arg1 = "notLessThan у oneOf с несколькими числовыми вариантами",
            arg2 = makeSeveralVariantsOrderFields(),
            arg3 = SEVERAL_VARIANTS_ORDER_CODE,
        ),
        case(
            arg1 = "defaultsTo у параметра — та же реализация",
            arg2 = makeStatesFields(),
            arg3 = SAME_IMPLEMENTATION_CODE,
        ),
        case(
            arg1 = "необязательный массив — не пустой",
            arg2 = makeOptionalItemsFields(),
            arg3 = NOT_EMPTY_CODE,
        ),
        case(
            arg1 = "обязательный массив — без проверки",
            arg2 = makeRequiredItemsFields(),
            arg3 = NO_CHECK_CODE,
        ),
    ) { _, fields, expected ->
        shouldReturnTest(makeCode(expected)) {
            code.getCode(fields)
        }
    }

    shouldThrowWithMessageTest<IllegalStateException>(message = "max: notLessThan у поля без числа") {
        code.getCode(makeNotNumberOrderFields())
    }

    shouldThrowWithMessageTest<IllegalStateException>(message = NO_NUMBER_MESSAGE) {
        code.getCode(makeNoNumberVariantOrderFields())
    }
})
