pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "anyversary"

// core: shared domain (Kotlin Multiplatform). composeApp: shared UI (Compose Multiplatform).
// androidApp: the Android entry point. iosApp/ is the Xcode project, outside Gradle.
include(":core")
include(":composeApp")
include(":androidApp")
