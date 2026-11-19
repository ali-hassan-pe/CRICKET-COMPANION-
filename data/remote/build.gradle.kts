plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.jetbrains.kotlin.android)
    alias(libs.plugins.kotlin.kapt)
    alias(libs.plugins.hilt.kotlin.android)
}

android {
    namespace = "com.yourcompany.androidbase.data.remote"
    compileSdk = 35
    defaultConfig {
        minSdk = 24
        lint.targetSdk = 35
        buildConfigField("String", "BASE_URL", "\"https://api.example.com/\"")
    }
    buildFeatures {
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okHttp)
    implementation(libs.okHttp.logging)
    implementation(libs.timber)
    implementation(libs.hilt)
    kapt(libs.hilt.google.android.compiler)
    kapt(libs.hilt.androidx.compiler)
    implementation(project(":core"))
    implementation(project(":models"))
    implementation(project(":domain"))
    implementation(project(":extensionmodule"))
    testImplementation(libs.junit4)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(project(":models"))
    testImplementation(project(":extensionmodule"))
}
