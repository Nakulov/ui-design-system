package io.github.nakulov.uidesign.runtime

/**
 * Геттер value class с `Companion` (его даёт `@Serializable`): Kover такой геттер не отфильтровывает, а тестом его не
 * вызвать. Помеченный геттер исключён из покрытия в `models/build.gradle.kts`.
 */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.PROPERTY_GETTER)
internal annotation class ValueClassGetter
