plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.standards.kotlin)
}

dependencies {
    // Дерево JsonElement без плагина сериализации: генератор читает контракты как дерево, классов под них нет.
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinpoet)
    // Стиль вывода — тот же ktlint, что в detekt стандарта; без реализации slf4j он печатает предупреждение в stderr.
    implementation(libs.ktlint.rule.engine)
    implementation(libs.ktlint.ruleset.standard)
    runtimeOnly(libs.slf4j.nop)
    testImplementation(libs.kotestkit)
    testImplementation(libs.mockk)
}

// Kotest — на JUnit Platform: плагин standards.kotlin его не включает, без строки Gradle не найдёт спеки.
// DiskFilesSpec читает настоящие папки, KtlintFormatterSpec — настоящий .editorconfig: пути — свойствами.
val editorConfig = rootProject.layout
    .projectDirectory
    .file(/* path = */ "../.editorconfig")

tasks.test {
    useJUnitPlatform()
    inputs.file(editorConfig)
    systemProperty(
        /* name = */ "generator.editorconfig",
        /* value = */ editorConfig.asFile
            .path,
    )
    systemProperty(
        /* name = */ "generator.fixtures",
        /* value = */ layout.projectDirectory
            .dir(/* path = */ "src/test/fixtures")
            .asFile
            .path,
    )
}

// Порог — замер после генератора с округлением вниз (KT-TEST-7). Поднимается, не снижается.
standards {
    coverageMinBound = 98
}

kover {
    reports {
        filters {
            excludes {
                // Точка входа: exitProcess завершает JVM, в тестах её не вызвать (KT-TEST-7).
                classes("io.github.nakulov.uidesign.generator.MainKt")
            }
        }
    }
}
