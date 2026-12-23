// Плагины модулей — один раз на сборку: без apply false каждый модуль грузит Kotlin Gradle Plugin своим загрузчиком
// классов, и модули видят разные копии плагина.
plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.standards.kotlin) apply false
}
