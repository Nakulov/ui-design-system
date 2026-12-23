pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
        // Плагин соглашений standards.kotlin — из GitHub Packages репозитория стандартов.
        maven {
            url = uri(/* path = */ "https://maven.pkg.github.com/Nakulov/engineering-standards")
            credentials {
                username = providers.gradleProperty(/* propertyName = */ "gpr.user")
                    .orNull
                password = providers.gradleProperty(/* propertyName = */ "gpr.key")
                    .orNull
            }
        }
    }
}
plugins {
    // Версия строкой, а не из gradle/libs.versions.toml: в plugins {} файла settings каталог ещё недоступен.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()

        // KotestKit нужен только тестам; в CI учётные данные — GITHUB_TOKEN с packages: read.
        maven {
            url = uri(/* path = */ "https://maven.pkg.github.com/Nakulov/KotestKit")
            credentials {
                username = providers.gradleProperty(/* propertyName = */ "gpr.user")
                    .orNull
                password = providers.gradleProperty(/* propertyName = */ "gpr.key")
                    .orNull
            }
        }
    }
}

// Ссылки на модули без строк: projects.generator вместо project(":generator"); опечатку ловит компилятор.
enableFeaturePreview(/* name = */ "TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "ui-design-system"

include("generator")
include("models")
include("renderers")
