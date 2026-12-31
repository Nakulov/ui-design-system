import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.compose)
    // serializer<Component>() в readSample спеки Render подставляет плагин, а не поиск через рефлексию.
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.standards.kotlin)
    `maven-publish`
}

// Генератор — JAR модуля :generator с зависимостями: generateRenderers запускает его как программу.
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

// Вход — как у :models: контракты, схема и имена ролей демо-темы — для спеки Render на образцах; вывод — build/.
val contracts = rootProject.layout
    .projectDirectory
    .dir(/* path = */ "../contracts")
val schema = rootProject.layout
    .projectDirectory
    .file(/* path = */ "../schemas/contract.schema.json")
val themes = rootProject.layout
    .projectDirectory
    .dir(/* path = */ "../themes/default")
// Стиль вывода: генератор форматирует код по настройкам репозитория.
val editorConfig = rootProject.layout
    .projectDirectory
    .file(/* path = */ "../.editorconfig")
val basePackage = "io.github.nakulov.uidesign"
// Имя артефакта — с префиксом uidesign: по имени модуля (io.github.nakulov:renderers) не видно, чей это интерфейс.
val artifactName = "uidesign-renderers"
val generatedDir = layout.buildDirectory.dir(/* path = */ "generated/renderers/commonMain")
val generatedTestDir = layout.buildDirectory.dir(/* path = */ "generated/renderers/desktopTest")

// Свой запуск генератора, а не вывод :models:generateModels: ссылка на задачу соседнего модуля — против изоляции
// проектов, а модуль без Compose не выпускает код с Compose.
val generateRenderers = tasks.register<JavaExec>(name = "generateRenderers") {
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
                "renderers",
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
    // Эталон публичного API — api/<цель>/renderers.api в git: изменение API видно в диффе PR, а checkKotlinAbi в
    // check валит сборку с необновлённым эталоном. DSL экспериментальный, без opt-in не компилируется.
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()
    // Части целей — uidesign-renderers-android и -desktop. Имя цели — в переменную: внутри mavenPublication {}
    // name — уже имя публикации. Цель metadata своей публикации не даёт: корень называет publishing {} ниже.
    targets.configureEach {
        val targetName = name
        mavenPublication {
            artifactId = "$artifactName-$targetName"
        }
    }
    jvm(name = "desktop")
    android {
        namespace = "$basePackage.renderers"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
    sourceSets {
        commonMain {
            kotlin.srcDir(generateRenderers.map { _ -> generatedDir.get() })
            // Модели и Modifier — в публичных сигнатурах интерфейса отрисовки; foundation и material подключает
            // библиотека (#356).
            dependencies {
                api(projects.models)
                api(libs.compose.runtime)
                api(libs.compose.ui)
            }
        }
        named(/* name = */ "desktopTest") {
            kotlin.srcDir(generateRenderers.map { _ -> generatedTestDir.get() })
            // Образцы — ресурсы спеки Render: путь ресурса — от contracts/, как в спеке образцов :models.
            resources.srcDir(contracts)
            resources.include("**/samples/**")
            dependencies {
                implementation(libs.kotestkit)
                implementation(libs.mockk)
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

// Покрытие — сгенерированного Render: рукописного кода в commonMain нет, Render проверяет спека на образцах.
// Порог — замер с округлением вниз (KT-TEST-7). Поднимается, не снижается.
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
