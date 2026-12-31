package io.github.nakulov.uidesign.generator.formatting

import io.github.nakulov.uidesign.generator.files.TextFile

internal interface KotlinFormatter {

    // Порядок и пути файлов не меняются.
    fun format(files: List<TextFile>): List<TextFile>
}
