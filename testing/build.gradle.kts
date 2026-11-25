// Shared test helpers (fakes, MainDispatcherRule). Used only by test source sets.
plugins {
    alias(libs.plugins.jetbrains.kotlin.jvm)
    alias(libs.plugins.ktlint)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    api(project(":domain"))
    api(libs.junit4)
    api(libs.kotlinx.coroutines.test)
}
