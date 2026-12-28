pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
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

rootProject.name = "lanternfish-launcher"
include(":app", ":core:domain", ":core:icons", ":core:designsystem", ":core:ui", ":core:data", ":core:update", ":core:report", ":core:navigation", ":core:testing")
include(":feature:home", ":feature:apps", ":feature:settings", ":feature:report", ":feature:screensaver", ":feature:background")
