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

rootProject.name = "callisto-keys"

include(":app")
include(":core:common")
include(":core:ai")
include(":core:clipboard")
include(":core:designsystem")
include(":core:language")
include(":core:media")
include(":core:personalization")
include(":core:preferences")
include(":core:testing")
include(":core:voice")
include(":domain")
include(":data")
include(":keyboard:engine")
include(":keyboard:presentation")
include(":keyboard:service")
include(":keyboard:swipe")
include(":keyboard:theme")
include(":feature:onboarding")
include(":feature:dashboard")
include(":feature:personalization")
include(":feature:settings")
include(":feature:themes")
