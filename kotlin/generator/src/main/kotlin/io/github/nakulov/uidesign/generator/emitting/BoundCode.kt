package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.PropertySpec
import io.github.nakulov.uidesign.generator.linking.Field
import io.github.nakulov.uidesign.generator.linking.TypeUse

private const val COMPARISON_FORMAT = "%N·%L·%L"
private const val OPTIONAL_FORMAT = "%N·==·null·||·%L"
private const val LITERAL_FORMAT = "%L"
private const val NAME_SEPARATOR = "_"

// Числа, понятные без имени: их пропускает и `MagicNumber` (KT-CLASS-3).
private val PLAIN_LIMITS = setOf(
    -1.0,
    0.0,
    1.0,
    2.0,
)

// Границы числа (docs/project/contracts/format.md, «Границы чисел»): условие для `require` и константа над классом —
// `FONT_WEIGHT_MIN`. `owner` — вариант `oneOf`: варианты лежат в одном файле, имена их полей могут совпасть.
internal class BoundCode(
    private val types: TypeNames,
    private val values: ValueCode,
) {

    fun getChecks(field: Field, owner: String?): List<Pair<CodeBlock, String>> = getLimits(field).map { limit ->
        val condition = getCondition(
            field,
            limit,
            owner,
        )
        val kind = limit.kind
        condition to "${field.name}: ${kind.problem} ${values.getShortNumber(limit.value)}"
    }

    fun getConstants(fields: List<Field>, owner: String?): List<PropertySpec> = fields.flatMap { field ->
        getLimits(field).filter { limit -> limit.value !in PLAIN_LIMITS }
            .map { limit ->
                val name = getConstantName(
                    field,
                    limit,
                    owner,
                )
                PropertySpec.builder(name, types.getTypeName(field.type))
                    .addModifiers(KModifier.PRIVATE, KModifier.CONST)
                    .initializer(LITERAL_FORMAT, limit.code)
                    .build()
            }
    }

    private fun getLimits(field: Field): List<BoundLimit> {
        val type = field.type as? TypeUse.Primitive ?: return emptyList()
        return BoundKind.entries
            .mapNotNull { kind ->
                kind.findLimit(field.bounds)
                    ?.let { value ->
                        BoundLimit(
                            kind = kind,
                            value = value,
                            code = values.getNumber(value, type.kind),
                        )
                    }
            }
    }

    private fun getCondition(
        field: Field,
        limit: BoundLimit,
        owner: String?,
    ): CodeBlock {
        val operand = if (limit.value in PLAIN_LIMITS) {
            limit.code
        } else {
            getConstantName(
                field,
                limit,
                owner,
            )
        }
        val comparison = CodeBlock.of(
            COMPARISON_FORMAT,
            field.name,
            limit.kind
                .operator,
            operand,
        )
        return if (field.isRequired) {
            comparison
        } else {
            CodeBlock.of(
                OPTIONAL_FORMAT,
                field.name,
                comparison,
            )
        }
    }

    private fun getConstantName(
        field: Field,
        limit: BoundLimit,
        owner: String?,
    ): String = listOfNotNull(
        owner?.let { variant -> KotlinNames.toConstant(variant) },
        KotlinNames.toConstant(field.name),
        limit.kind
            .name,
    ).joinToString(NAME_SEPARATOR)
}
