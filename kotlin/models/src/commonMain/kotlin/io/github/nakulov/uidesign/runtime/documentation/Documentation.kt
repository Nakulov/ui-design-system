package io.github.nakulov.uidesign.runtime.documentation

/**
 * Документация модели из её контракта (docs/project/contracts/format.md, «Типы в коде»). Сохраняется в jar: её видно в
 * исходниках модели и читает процессор.
 *
 * @property description назначение типа, поля, варианта или значения перечисления.
 * @property behavior раздел «Поведение» README сущности в Markdown — только у класса главного контракта; пустая строка,
 * если раздела нет. Строки — с отступом кода: перед чтением нужен `trimIndent()`.
 */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.PROPERTY)
public annotation class Documentation(
    public val description: String,
    public val behavior: String = "",
)
