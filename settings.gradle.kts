pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        google()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
        google()
    }
}

rootProject.name = "Formicarium"

include(":core:domain")
include(":core:simulation")
include(":core:snapshot")
include(":core:data")
include(":designsystem")
include(":app")
include(":macrobenchmark")
