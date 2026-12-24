package io.github.nakulov.uidesign.generator.reading

private const val HEADING = "## Поведение"
private const val HEADING_PREFIX = "## "
private const val LINE_BREAK = "\n"

// Раздел «Поведение» README сущности (docs/project/contracts/files.md): текст до следующего раздела вместе с
// подразделами `###`; null — раздела нет или он пуст.
internal class BehaviorSection {

    fun findText(readme: String): String? = readme.lines()
        .dropWhile { line -> line.trimEnd() != HEADING }
        .drop(n = 1)
        .takeWhile { line -> !line.startsWith(HEADING_PREFIX) }
        .dropWhile { line -> line.isBlank() }
        .dropLastWhile { line -> line.isBlank() }
        .takeIf { lines -> lines.isNotEmpty() }
        ?.joinToString(separator = LINE_BREAK)
}
