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
public annotation class Release(
    public val platform: Platform,
    public val status: ReleaseStatus,
    public val version: String = "",
)
