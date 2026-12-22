plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.standards.kotlin)
}

dependencies {
    // Дерево JsonElement без плагина сериализации: генератор читает контракты как дерево, классов под них нет.
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinpoet)
    testImplementation(libs.kotestkit)
    testImplementation(libs.mockk)
}

// Kotest — на JUnit Platform: плагин standards.kotlin его не включает, без строки Gradle не найдёт спеки.
// DiskFilesSpec читает настоящие папки: путь к данным тестов — свойством.
tasks.test {
    useJUnitPlatform()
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
                // Точка входа: exitProcess завершает JVM, в тестах её не вызвать (KT-TEST-7); проверяется задачей
                // :models:generateModels на настоящих контрактах и на контракте с ошибкой (задача 11).
                classes("io.github.nakulov.uidesign.generator.MainKt")
            }
        }
    }
}
