package io.github.nakulov.uidesign.runtime.documentation

/**
 * Документация модели из её контракта (docs/project/contracts/format.md, «Типы в коде»). Сохраняется в jar: её видно в
 * исходниках модели и читает процессор.
 *
 * @property description назначение типа, поля, варианта или значения перечисления.
 */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.PROPERTY)
annotation class Documentation(
    val description: String,
)
