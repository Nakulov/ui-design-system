package io.github.nakulov.uidesign.generator.linking

// Что контракт говорит о типе, поле или варианте: из этого вывод делает аннотации (format.md, «Типы в коде»). Без
// текста — то, чего в контрактах нет: `TextEvent` и его варианты, поле `value` варианта.
internal data class Documentation(
    val releases: List<Release> = emptyList(),
    val description: String? = null,
    val behavior: String? = null,
)
