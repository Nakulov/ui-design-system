package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.joinToCode
import io.github.nakulov.uidesign.generator.linking.Declaration
import io.github.nakulov.uidesign.generator.linking.Field
import io.github.nakulov.uidesign.generator.linking.Name
import io.github.nakulov.uidesign.generator.linking.TypeUse
import io.github.nakulov.uidesign.generator.linking.Variant
import io.github.nakulov.uidesign.generator.reading.Constructs

private const val REQUIRE_FORMAT = "require(%L)·{·%S·}"
private const val SAME_CLASS_FORMAT = "%N::class·==·%N::class"
private const val NOT_EMPTY_FORMAT = "%N·==·null·||·%N.isNotEmpty()"
private const val COMPARISON_FORMAT = "%N·%L·%L"
private const val OPTIONAL_FORMAT = "%N·==·null·||·%L"
private const val ORDER_FORMAT = "%L·>=·%L"
private const val ELVIS_FORMAT = "(%L·?:·%L)"
private const val NUMBER_FORMAT = "%N%LtoDouble()"
private const val VALUE_FORMAT = "%N%Lvalue%LtoDouble()"
private const val VARIANT_FORMAT = "(%N·as?·%T)%L?.toDouble()"
private const val VALUE_STEP = "?.value"
private const val ELVIS_SEPARATOR = "·?:·"
private const val UPPER = "Double.POSITIVE_INFINITY"
private const val LOWER = "Double.NEGATIVE_INFINITY"
private const val AT_LEAST = ">="
private const val ABOVE = ">"
private const val AT_MOST = "<="
private const val CALL = "."
private const val SAFE_CALL = "?."
private val NUMBERS = setOf(TypeUse.Primitive(kind = Constructs.INTEGER), TypeUse.Primitive(kind = Constructs.FLOAT))

// Границы чисел — `require` в конструкторе (docs/project/contracts/format.md, «Границы чисел», правило 6). У
// `notLessThan` сравниваются числа: вариант без числа даёт бесконечность и подходит всегда (правило 3).
// `defaultsTo` у параметра — та же реализация, что у поля по умолчанию («Компоненты и базовая модель»);
// необязательный массив — не пустой (правило 5 «Записи значений»).
internal class RequireCode(
    private val declarations: Map<Name, Declaration>,
    private val types: TypeNames,
    private val values: ValueCode,
) {

    fun getCode(fields: List<Field>): CodeBlock {
        val builder = CodeBlock.builder()
        fields.flatMap { field -> getChecks(field, fields) }
            .forEach { (condition, message) ->
                builder.addStatement(
                    REQUIRE_FORMAT,
                    condition,
                    message,
                )
            }
        return builder.build()
    }

    private fun getChecks(field: Field, fields: List<Field>): List<Pair<CodeBlock, String>> {
        val order = fields.firstOrNull { sibling -> sibling.name == field.notLessThan }
            ?.let { lower -> getOrder(field, lower) to "${field.name}: меньше ${lower.name}" }
        val sameImplementation = fields.firstOrNull { sibling ->
            field.type == TypeUse.Parameter && sibling.name == field.defaultsTo
        }
            ?.let { default ->
                CodeBlock.of(SAME_CLASS_FORMAT, field.name, default.name) to
                    "${field.name}: другая реализация, чем ${default.name}"
            }
        val notEmpty = if (!field.isRequired && field.type is TypeUse.Items) {
            CodeBlock.of(NOT_EMPTY_FORMAT, field.name, field.name) to "${field.name}: пустой массив"
        } else {
            null
        }
        return getBoundChecks(field) + listOfNotNull(order, sameImplementation, notEmpty)
    }

    private fun getBoundChecks(field: Field): List<Pair<CodeBlock, String>> {
        val kind = (field.type as? TypeUse.Primitive)?.kind ?: return emptyList()
        val bounds = field.bounds
        val min = bounds.min?.let { limit ->
            getBoundCheck(
                field = field,
                kind = kind,
                operator = AT_LEAST,
                limit = limit,
                problem = "меньше",
            )
        }
        val above = bounds.exclusiveMin?.let { limit ->
            getBoundCheck(
                field = field,
                kind = kind,
                operator = ABOVE,
                limit = limit,
                problem = "должно быть больше",
            )
        }
        val max = bounds.max?.let { limit ->
            getBoundCheck(
                field = field,
                kind = kind,
                operator = AT_MOST,
                limit = limit,
                problem = "больше",
            )
        }
        return listOfNotNull(
            min,
            above,
            max,
        )
    }

    private fun getBoundCheck(
        field: Field,
        kind: String,
        operator: String,
        limit: Double,
        problem: String,
    ): Pair<CodeBlock, String> {
        val bound = getBound(
            field,
            operator,
            values.getNumber(limit, kind),
        )
        return bound to "${field.name}: $problem ${values.getShortNumber(limit)}"
    }

    private fun getBound(
        field: Field,
        operator: String,
        limit: String,
    ): CodeBlock {
        val comparison = CodeBlock.of(
            COMPARISON_FORMAT,
            field.name,
            operator,
            limit,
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

    private fun getOrder(upper: Field, lower: Field): CodeBlock = CodeBlock.of(
        ORDER_FORMAT,
        getNumber(upper, UPPER),
        getNumber(lower, LOWER),
    )

    private fun getNumber(field: Field, fallback: String): CodeBlock {
        val (access, isNullable) = getAccess(field)
        return if (isNullable) {
            CodeBlock.of(
                ELVIS_FORMAT,
                access,
                fallback,
            )
        } else {
            access
        }
    }

    // Шкала с величинами и именованный тип читают `value`.
    private fun getAccess(field: Field): Pair<CodeBlock, Boolean> {
        val call = if (field.isRequired) {
            CALL
        } else {
            SAFE_CALL
        }
        val type = field.type
        val declaration = (type as? TypeUse.Declared)?.let { declared -> declarations[declared.name] }
        val isShared = declaration is Declaration.NamedType || (declaration as? Declaration.UnionType)?.shared != null
        return when {
            type is TypeUse.Primitive -> CodeBlock.of(
                NUMBER_FORMAT,
                field.name,
                call,
            ) to !field.isRequired

            isShared -> CodeBlock.of(
                VALUE_FORMAT,
                field.name,
                call,
                call,
            ) to !field.isRequired

            declaration is Declaration.UnionType -> getVariantsAccess(field.name, declaration) to true

            else -> error(message = "${field.name}: notLessThan у поля без числа")
        }
    }

    // Выбран один вариант из всех: число берётся у первого приведения, которое подошло.
    private fun getVariantsAccess(name: String, union: Declaration.UnionType): CodeBlock {
        val accesses = union.variants
            .filterIsInstance<Variant.Data>()
            .mapNotNull { data -> findVariantAccess(name, union, data) }
        if (accesses.isEmpty()) {
            val path = "${union.name.directory}/${union.name.simple}"
            error(message = "$name: notLessThan у oneOf «$path» без числового варианта")
        }
        return accesses.joinToCode(separator = ELVIS_SEPARATOR)
    }

    private fun findVariantAccess(
        name: String,
        union: Declaration.UnionType,
        data: Variant.Data,
    ): CodeBlock? {
        val type = data.fields
            .firstOrNull { field -> field.name == Constructs.VALUE }
            ?.type
        val path = when {
            type in NUMBERS -> VALUE_STEP
            type is TypeUse.Declared && isNumberWrapper(type) -> VALUE_STEP + VALUE_STEP
            else -> return null
        }
        return CodeBlock.of(
            VARIANT_FORMAT,
            name,
            types.getClassName(TypeUse.Declared(name = union.name, variant = data.name)),
            path,
        )
    }

    // Именованный тип над числом или объект со свойством `value`-числом: число лежит в их `value`.
    private fun isNumberWrapper(type: TypeUse.Declared): Boolean = when (val declaration = declarations[type.name]) {
        is Declaration.NamedType ->
            TypeUse.Primitive(kind = declaration.kind) in NUMBERS

        is Declaration.ObjectType ->
            declaration.fields
                .any { field -> field.name == Constructs.VALUE && field.type in NUMBERS }

        else -> false
    }
}
