package io.github.nakulov.uidesign.generator.linking

import io.github.nakulov.kotestkit.case
import io.github.nakulov.kotestkit.shouldReturnTest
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
})
