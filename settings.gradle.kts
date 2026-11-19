pluginManagement {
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
        maven { url = uri("https://jitpack.io") }
    }
}

apply(from = "environments.gradle.kts")

include(":app")
include(":core")
include(":data:remote")
include(":data:local")
include(":domain")
include(":models")
include(":extensionmodule")

rootProject.name = "AndroidBaseApp"
