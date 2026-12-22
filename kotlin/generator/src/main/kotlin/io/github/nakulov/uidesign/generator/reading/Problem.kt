package io.github.nakulov.uidesign.generator.reading

internal data class Problem(
    val file: String,
    val place: String,
    val message: String,
) {

    fun toLine(): String = if (place.isEmpty()) {
        "$file: $message"
    } else {
        "$file, $place: $message"
    }
}
