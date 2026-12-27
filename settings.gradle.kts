pluginManagement {
    includeBuild("build-logic")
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

rootProject.name = "Islamic Calendar"
include(":app")
include(":app-qibla")
include(":app-prayer")

// Reusable building blocks, so the Qibla and prayer times can go into other apps.
include(":core:designsystem")
include(":core:ui")
include(":core:location")
include(":core:sensors")
include(":core:camera")
include(":core:reminders")
include(":feature:prayer-times")
include(":feature:qibla")
include(":feature:events")
include(":feature:settings")
 
