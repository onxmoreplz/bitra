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

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "HabitTracker"
include(":app")
include(":core:data")
include(":core:database")
include(":core:designsystem")
include(":core:domain")
include(":core:jarscene")
include(":core:model")
include(":core:physics")
include(":core:testing")
include(":feature:account")
include(":feature:archive")
include(":feature:photo-frame")
include(":feature:calendar")
include(":feature:diary")
include(":feature:habit-create")
include(":feature:habit-detail")
include(":feature:habit-list")
include(":feature:join-jar")
include(":feature:onboarding")
include(":feature:paywall")
include(":feature:reminder")
include(":feature:settings")
include(":feature:widget")
