package io.github.nakulov.uidesign.runtime

import kotlin.jvm.JvmInline

private const val MAX_ARGB = 0xFFFFFFFFL

/** Цвет sRGB с прозрачностью `0xAARRGGBB` (docs/project/contracts/format.md, «Запись значений», правило 6). */
@JvmInline
value class ColorValue(
    val argb: Long,
) {

    init {
        require(argb in 0..MAX_ARGB) { "argb: вне 0x00000000..0xFFFFFFFF" }
    }
}
