plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.standards.kotlin)
}

// Генератор — JAR модуля :generator с зависимостями: generateModels запускает его как программу.
val generator by configurations.creating {
    isCanBeConsumed = false
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
    }
}

dependencies {
    generator(projects.generator)
}

// Вход — контракты и схема репозитория, вывод — build/: сгенерированный код в git не хранится.
val contracts = rootProject.layout
    .projectDirectory
    .dir(/* path = */ "../contracts")
val schema = rootProject.layout
    .projectDirectory
    .file(/* path = */ "../schemas/contract.schema.json")
val basePackage = "io.github.nakulov.uidesign"
val generatedDir = layout.buildDirectory.dir(/* path = */ "generated/contracts/commonMain")

val generateModels = tasks.register<JavaExec>(name = "generateModels") {
    classpath = generator
    mainClass = "io.github.nakulov.uidesign.generator.MainKt"
    inputs.dir(contracts)
    inputs.file(schema)
    outputs.dir(generatedDir)
    argumentProviders.add(
        CommandLineArgumentProvider {
            listOf(
                contracts.asFile
                    .path,
                schema.asFile
                    .path,
                generatedDir.get()
                    .asFile
                    .path,
                basePackage,
            )
        },
    )
}

kotlin {
    jvm(name = "desktop")
    android {
        namespace = "$basePackage.models"
        compileSdk = 36
        minSdk = 24
    }
    sourceSets {
        commonMain {
            kotlin.srcDir(generateModels)
            // Модели — в API модуля: продукт разбирает их тем же kotlinx.serialization.
            dependencies {
                api(libs.kotlinx.serialization.json)
            }
        }
        named(/* name = */ "desktopTest") {
            dependencies {
                implementation(libs.kotestkit)
                implementation(libs.kotestkit.serialization)
            }
        }
    }
}

// Kotest — на JUnit Platform: плагин standards.kotlin его не включает, без строки Gradle не найдёт спеки.
tasks.named<Test>(name = "desktopTest") {
    useJUnitPlatform()
}

// Правила проекта поверх стандарта: тестовые source set'ы KMP (`desktopTest`) не попадают под маску
// `**/test/**` стандарта.
detekt {
    config.from(rootProject.file(/* path = */ "detekt-project.yml"))
}

// Сгенерированный код detekt не проверяет: его вид задаёт KotlinPoet, правила вывода — генератор и его тесты.
tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
    exclude { element ->
        element.file
            .startsWith(
                generatedDir.get()
                    .asFile,
            )
    }
}

// Покрытие — только рукописного runtime: сгенерированные модели — данные, их поведение проверяют спеки desktopTest.
kover {
    reports {
        filters {
            includes {
                packages("$basePackage.runtime", "$basePackage.runtime.json")
            }
            excludes {
                // KotlinValueClassFilter (intellij-coverage) не скрывает геттер value class, когда у класса есть
                // статическое поле Companion (его даёт @Serializable). Снять, когда это исправят в intellij-coverage.
                annotatedBy("$basePackage.runtime.ValueClassGetter")
            }
        }
    }
}

// Порог — замер после ColorValue с округлением вниз (KT-TEST-7). Поднимается, не снижается.
standards {
    coverageMinBound = 100
}
