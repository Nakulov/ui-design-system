package io.github.nakulov.uidesign.runtime.documentation

/**
 * Выпуск на одной платформе — как записан в `releaseVersions` контракта. Платформы в аннотациях нет — действует статус
 * владельца (docs/project/contracts/release.md, «Наследование статусов»).
 *
 * @property platform целевая платформа.
 * @property status статус выпуска.
 * @property version версия библиотеки платформы; пустая строка — в контракте не указана.
 */
@Repeatable
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.PROPERTY)
annotation class Release(
    val platform: Platform,
    val status: ReleaseStatus,
    val version: String = "",
)
