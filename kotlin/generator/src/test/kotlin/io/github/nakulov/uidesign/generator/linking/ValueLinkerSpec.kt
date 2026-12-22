package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
import io.github.nakulov.kotestkit.shouldThrowWithMessageTest
import io.github.nakulov.kotestkit.withGivens
import io.github.nakulov.uidesign.generator.reading.Constructs
import io.kotest.core.spec.style.BehaviorSpec
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

class ValueLinkerSpec : BehaviorSpec({
    val sources = makeChoiceSources()
    val index = ContractIndex(sources)
    val resolver = TypeResolver(index, ContractGraph(index, sources))
    val linker = ValueLinker(index, resolver)

    withGivens(
        nameFn = { case -> "значение: ${case.arg1}" },
        case(
            arg1 = "цвет",
            arg2 = JsonPrimitive(value = CHOICE_COLOR),
            arg3 = TypeUse.Primitive(kind = Constructs.COLOR),
            arg4 = makeColorLiteral(),
        ),
        case(
            arg1 = "значение перечисления",
            arg2 = JsonPrimitive(value = KIND_ENTRY),
            arg3 = makeChoiceType(simple = KIND_TYPE),
            arg4 = Value.Single(type = makeChoiceType(simple = KIND_TYPE, variant = KIND_ENTRY)),
        ),
        case(
            arg1 = "развёрнутое значение oneOf",
            arg2 = JsonPrimitive(value = KIND_ENTRY),
            arg3 = makeChoiceType(simple = CHOICE_TYPE),
            arg4 = Value.Single(type = makeChoiceType(simple = CHOICE_TYPE, variant = KIND_ENTRY)),
        ),
        case(
            arg1 = "вариант с type",
            arg2 = makeVariantJson(variant = COUNT_VARIANT, inner = JsonPrimitive(value = 3)),
            arg3 = makeChoiceType(simple = CHOICE_TYPE),
            arg4 = makeCountValue(),
        ),
        case(
            arg1 = "вариант с именованным типом",
            arg2 = makeVariantJson(variant = RATIO_VARIANT, inner = JsonPrimitive(value = 5)),
            arg3 = makeChoiceType(simple = CHOICE_TYPE),
            arg4 = makeRatioValue(),
        ),
        case(
            arg1 = "вариант — объект без полей",
            arg2 = makeVariantJson(variant = NONE_VARIANT, inner = buildJsonObject {}),
            arg3 = makeChoiceType(simple = CHOICE_TYPE),
            arg4 = Value.Single(type = makeChoiceType(simple = CHOICE_TYPE, variant = NONE_VARIANT)),
        ),
        case(
            arg1 = "вариант — объект с переданным полем",
            arg2 = makeBoxJson(),
            arg3 = makeChoiceType(simple = CHOICE_TYPE),
            arg4 = makeBoxValue(),
        ),
        case(
            arg1 = "custom роли",
            arg2 = makeVariantJson(variant = Constructs.CUSTOM, inner = JsonPrimitive(value = CHOICE_COLOR)),
            arg3 = makeChoiceType(simple = TINT_TYPE),
            arg4 = makeTintValue(),
        ),
    ) { _, json, type, expected ->
        shouldReturnTest(expected) {
            linker.makeValue(
                json = json,
                type = type,
                at = makeChoiceAt(),
            )
        }
    }

    withGivens(
        nameFn = { case -> "нарушение формата: ${case.arg1}" },
        case(
            arg1 = "нет варианта",
            arg2 = makeVariantJson(variant = MISSING_VARIANT, inner = JsonPrimitive(value = 1)),
            arg3 = makeChoiceType(simple = CHOICE_TYPE),
            arg4 = NO_VARIANT_MESSAGE,
        ),
        case(
            arg1 = "не вариант",
            arg2 = buildJsonObject {},
            arg3 = makeChoiceType(simple = CHOICE_TYPE),
            arg4 = NOT_VARIANT_MESSAGE,
        ),
        case(
            arg1 = "не объект",
            arg2 = JsonPrimitive(value = 3),
            arg3 = makeChoiceType(simple = BOX_TYPE),
            arg4 = NOT_OBJECT_MESSAGE,
        ),
        case(
            arg1 = "не имя значения",
            arg2 = JsonPrimitive(value = 1),
            arg3 = makeChoiceType(simple = KIND_TYPE),
            arg4 = NOT_ENTRY_MESSAGE,
        ),
        case(
            arg1 = "значение payload",
            arg2 = JsonPrimitive(value = 1),
            arg3 = TypeUse.Primitive(kind = Constructs.PAYLOAD),
            arg4 = PAYLOAD_MESSAGE,
        ),
        case(
            arg1 = "значение массива",
            arg2 = JsonPrimitive(value = 1),
            arg3 = makeIntegerItems(),
            arg4 = ITEMS_MESSAGE,
        ),
        case(
            arg1 = "роль по имени",
            arg2 = JsonPrimitive(value = ROLE_NAME),
            arg3 = makeChoiceType(simple = TINT_TYPE),
            arg4 = ROLE_MESSAGE,
        ),
    ) { _, json, type, message ->
        shouldThrowWithMessageTest<IllegalStateException>(message) {
            linker.makeValue(
                json = json,
                type = type,
                at = makeChoiceAt(),
            )
        }
    }
})
