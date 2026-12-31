package io.github.nakulov.uidesign.generator.emitting

import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.joinToCode
import io.github.nakulov.uidesign.generator.linking.Value
import io.github.nakulov.uidesign.generator.reading.Constructs

private const val TYPE_FORMAT = "%T"
private const val CALL_FORMAT = "%T(%L)"
private const val COLUMN_FORMAT = "%T(\n⇥%L,\n⇤)"
private const val COLOR_FORMAT = "%T(argb·=·%L)"
private const val COLUMN_SEPARATOR = ",\n"
private const val COLUMN_SIZE = 3

// 120 символов строки без отступа и имени поля перед вызовом.
private const val LINE_LENGTH = 90
private val PACKAGE = Regex(pattern = "(?:[a-z0-9]+\\.)+(?=[A-Z])")
private const val RGB_END = 7
private const val ALPHA_END = 9
private const val OPAQUE = "FF"

// Значения — по docs/project/contracts/format.md, «Запись значений»; `·` — пробел без переноса строки KotlinPoet.
internal class ValueCode(
    private val names: KotlinNames,
    private val types: TypeNames,
) {

    fun getCode(value: Value): CodeBlock = when (value) {
        is Value.Literal -> getLiteral(value)
        is Value.Single -> CodeBlock.of(TYPE_FORMAT, types.getClassName(value.type))
        is Value.Construct -> getCall(value)
    }

    // `float` — с суффиксом `f`: иначе литерал Kotlin — Double.
    fun getNumber(number: Double, kind: String): String = if (kind == Constructs.INTEGER) {
        number.toLong()
            .toString()
    } else {
        "${getShortNumber(number)}f"
    }

    // Целое число — без `.0`.
    fun getShortNumber(number: Double): String = if (number % 1.0 == 0.0) {
        number.toLong()
            .toString()
    } else {
        number.toString()
    }

    // Столбиком — три аргумента и больше или вызов, который не поместится в строку (KT-FMT-11): ktlint перенёс бы и
    // вложенные вызовы, которым места хватает. Длина — без имён пакетов: в файле вместо них импорт.
    private fun getCall(value: Value.Construct): CodeBlock {
        val type = types.getClassName(value.type)
        val arguments = value.arguments
            .map { (name, argument) -> getArgument(name, argument) }
        val line = CodeBlock.of(
            CALL_FORMAT,
            type,
            arguments.joinToCode(separator = KotlinNames.ARGUMENT_SEPARATOR),
        )
        val length = PACKAGE.replace(line.toString(), replacement = "")
            .length
        return if (arguments.size < COLUMN_SIZE && length <= LINE_LENGTH) {
            line
        } else {
            CodeBlock.of(
                COLUMN_FORMAT,
                type,
                arguments.joinToCode(separator = COLUMN_SEPARATOR),
            )
        }
    }

    private fun getArgument(name: String, argument: Value): CodeBlock = CodeBlock.of(
        KotlinNames.ARGUMENT_FORMAT,
        KotlinNames.toFieldName(name, (argument as? Value.Literal)?.kind),
        getCode(argument),
    )

    private fun getLiteral(literal: Value.Literal): CodeBlock {
        val content = literal.json.content
        return when (literal.kind) {
            Constructs.STRING -> CodeBlock.of(KotlinNames.STRING_FORMAT, content)

            Constructs.FLOAT -> CodeBlock.of(
                KotlinNames.LITERAL_FORMAT,
                getNumber(content.toDouble(), Constructs.FLOAT),
            )

            Constructs.COLOR -> CodeBlock.of(
                COLOR_FORMAT,
                names.getRuntimeClass(KotlinNames.COLOR_VALUE),
                getArgb(content),
            )

            else -> CodeBlock.of(KotlinNames.LITERAL_FORMAT, content)
        }
    }

    // `#RRGGBB` или `#RRGGBBAA` → `0xAARRGGBBL` (format.md, «Запись значений», правило 6).
    private fun getArgb(color: String): String {
        val alpha = if (color.length == ALPHA_END) {
            color.substring(startIndex = RGB_END, endIndex = ALPHA_END)
        } else {
            OPAQUE
        }
        return "0x$alpha${color.substring(startIndex = 1, endIndex = RGB_END)}L"
    }
}
