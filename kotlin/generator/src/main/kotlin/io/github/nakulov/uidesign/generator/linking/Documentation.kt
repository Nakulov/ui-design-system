package io.github.nakulov.uidesign.generator.linking

// Что контракт говорит о типе или поле: из этого вывод делает аннотации (format.md, «Типы в коде»). Без текста —
// типы и поля, которых в контрактах нет: `TextEvent`, поле `value` варианта.
internal data class Documentation(
    val description: String? = null,
)
