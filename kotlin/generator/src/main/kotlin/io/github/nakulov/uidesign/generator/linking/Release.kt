package io.github.nakulov.uidesign.generator.linking

// Запись `releaseVersions` об одной платформе; платформа и статус — именами формата (`android`, `notReleased`).
internal data class Release(
    val platform: String,
    val status: String,
    val version: String? = null,
)
