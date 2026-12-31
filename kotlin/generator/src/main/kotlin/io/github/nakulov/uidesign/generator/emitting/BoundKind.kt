package io.github.nakulov.uidesign.generator.emitting

import io.github.nakulov.uidesign.generator.linking.Bounds

// Вид границы числа: оператор условия и слова сообщения; имя — окончание константы (`FONT_WEIGHT_MIN`).
internal enum class BoundKind(
    val operator: String,
    val problem: String,
) {
    MIN(operator = ">=", problem = "меньше"),
    EXCLUSIVE_MIN(operator = ">", problem = "должно быть больше"),
    MAX(operator = "<=", problem = "больше"),
    ;

    fun findLimit(bounds: Bounds): Double? = when (this) {
        MIN -> bounds.min
        EXCLUSIVE_MIN -> bounds.exclusiveMin
        MAX -> bounds.max
    }
}
