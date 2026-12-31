import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.standards.kotlin)
    `maven-publish`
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
// Имена ролей демо-темы — только для спеки образцов: библиотека ролей не содержит.
val themes = rootProject.layout
    .projectDirectory
    .dir(/* path = */ "../themes/default")
// Стиль вывода: генератор форматирует код по настройкам репозитория.
val editorConfig = rootProject.layout
    .projectDirectory
    .file(/* path = */ "../.editorconfig")
val basePackage = "io.github.nakulov.uidesign"
// Имя артефакта — с префиксом uidesign: по имени модуля (io.github.nakulov:models) не видно, чьи это модели.
val artifactName = "uidesign-models"
val generatedDir = layout.buildDirectory.dir(/* path = */ "generated/contracts/commonMain")
val generatedTestDir = layout.buildDirectory.dir(/* path = */ "generated/contracts/desktopTest")

val generateModels = tasks.register<JavaExec>(name = "generateModels") {
    classpath = generator
    mainClass = "io.github.nakulov.uidesign.generator.MainKt"
    inputs.dir(contracts)
    inputs.file(schema)
    inputs.dir(themes)
    inputs.file(editorConfig)
    outputs.dir(generatedDir)
    outputs.dir(generatedTestDir)
    argumentProviders.add(
        CommandLineArgumentProvider {
            listOf(
                "--target",
                "models",
                "--contracts",
                contracts.asFile
                    .path,
                "--schema",
                schema.asFile
                    .path,
                "--themes",
                themes.asFile
                    .path,
                "--editorconfig",
                editorConfig.asFile
                    .path,
                "--output",
                generatedDir.get()
                    .asFile
                    .path,
                "--test-output",
                generatedTestDir.get()
                    .asFile
                    .path,
                "--package",
                basePackage,
            )
        },
    )
}

kotlin {
    // Видимость API библиотеки — явная: объявление без `public` не компилируется и не попадает в API случайно.
    explicitApi()
    // Эталон публичного API — api/<цель>/models.api в git: изменение API видно в диффе PR, а checkKotlinAbi в check
    // валит сборку с необновлённым эталоном. DSL экспериментальный, без opt-in не компилируется.
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()
    // Части целей — uidesign-models-android и -desktop. Имя цели — в переменную: внутри mavenPublication {} name —
    // уже имя публикации. Цель metadata своей публикации не даёт: корень называет publishing {} ниже.
    targets.configureEach {
        val targetName = name
        mavenPublication {
            artifactId = "$artifactName-$targetName"
        }
    }
    jvm(name = "desktop")
    android {
        namespace = "$basePackage.models"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    sourceSets {
        commonMain {
            // Только модели: спека образцов из того же запуска генератора — в desktopTest.
            kotlin.srcDir(generateModels.map { _ -> generatedDir.get() })
            dependencies {
                api(libs.kotlinx.serialization.json)
            }
        }
        named(/* name = */ "desktopTest") {
            kotlin.srcDir(generateModels.map { _ -> generatedTestDir.get() })
            // Образцы — ресурсы спеки образцов: путь ресурса — от contracts/, как в shouldRoundTripTest.
            resources.srcDir(contracts)
            resources.include("**/samples/**")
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

// Сгенерированный код detekt не проверяет: его вид задаёт KotlinPoet, правила вывода — генератор и его тесты.
tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
    exclude { element ->
        listOf(generatedDir, generatedTestDir).any { dir ->
            element.file
                .startsWith(
                    dir.get()
                        .asFile,
                )
        }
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

// Корень KMP — артефакт, который подключает библиотека: части целей он находит по своему файлу .module.
publishing {
    publications.named<MavenPublication>(name = "kotlinMultiplatform") {
        artifactId = artifactName
    }
    repositories {
        // Учётные данные — свойства GitHubPackagesUsername и GitHubPackagesPassword; в CI — переменные
        // ORG_GRADLE_PROJECT_GitHubPackages*.
        maven {
            name = "GitHubPackages"
            url = uri(/* path = */ "https://maven.pkg.github.com/Nakulov/ui-design-system")
            credentials(PasswordCredentials::class)
        }
    }
}
