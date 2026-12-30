package io.github.nakulov.uidesign.runtime

import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

private const val MAX_ARGB = 0xFFFFFFFFL
private const val HEX_RADIX = 16
private const val ARGB_DIGITS = 8
private const val ALPHA_DIGITS = 2
private const val RGB_END = 7
private const val OPAQUE = "FF"
private val HEX = Regex(pattern = "#[0-9A-F]{6}([0-9A-F]{2})?")

/**
 * Цвет sRGB с прозрачностью `0xAARRGGBB` (docs/project/contracts/format.md, «Запись значений», правило 6). В JSON —
 * строка `#RRGGBB` или `#RRGGBBAA`.
 */
@JvmInline
@Serializable(with = ColorValueSerializer::class)
public value class ColorValue(
    @get:ValueClassGetter
    public val argb: Long,
) {

    init {
        require(argb in 0..MAX_ARGB) { "argb: вне 0x00000000..0xFFFFFFFF" }
    }

    /** Разбирает `#RRGGBB` (прозрачность `FF`) или `#RRGGBBAA` в верхнем регистре; другая запись — ошибка. */
    public constructor(hex: String) : this(argb = parseArgb(hex))

    /** Кратчайшая запись: `#RRGGBB` у непрозрачного цвета, иначе `#RRGGBBAA`. */
    public fun toHex(): String {
        val digits = argb.toString(radix = HEX_RADIX)
            .uppercase()
            .padStart(length = ARGB_DIGITS, padChar = '0')
        val alpha = digits.take(ALPHA_DIGITS)
        val rgb = digits.drop(ALPHA_DIGITS)
        return if (alpha == OPAQUE) {
            "#$rgb"
        } else {
            "#$rgb$alpha"
        }
    }
}

private fun parseArgb(hex: String): Long {
    require(HEX.matches(hex)) { "цвет «$hex»: ожидается #RRGGBB или #RRGGBBAA в верхнем регистре" }
    val alpha = hex.drop(RGB_END)
        .ifEmpty { OPAQUE }
    val rgb = hex.substring(startIndex = 1, endIndex = RGB_END)
    return (alpha + rgb).toLong(radix = HEX_RADIX)
}
