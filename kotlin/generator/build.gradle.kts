plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.standards.kotlin)
}

dependencies {
    // Дерево JsonElement без плагина сериализации: генератор читает контракты как дерево, классов под них нет.
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinpoet)
    testImplementation(libs.kotestkit)
}

// Kotest — на JUnit Platform: плагин standards.kotlin его не включает, без строки Gradle не найдёт спеки.
// DiskFilesSpec читает настоящие папки: путь к данным тестов — свойством.
tasks.test {
    useJUnitPlatform()
    systemProperty(
        /* name = */ "generator.fixtures",
        /* value = */ layout.projectDirectory.dir(/* path = */ "src/test/fixtures").asFile.path,
    )
}

// Порог — замер после вывода Kotlin с округлением вниз (KT-TEST-7). Поднимается, не снижается.
standards {
    coverageMinBound = 98
}
