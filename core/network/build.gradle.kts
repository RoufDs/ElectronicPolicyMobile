plugins {
    alias(libs.plugins.epolicy.kmpLibrary)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(project(":core:security"))
            api(libs.ktor.client.core)
            implementation(libs.ktor.client.contentNegotiation)
            implementation(libs.ktor.serialization.kotlinxJson)
            implementation(libs.ktor.client.auth)
            implementation(libs.ktor.client.logging)
            // Runtime-gated fake backend: the AGP 9 KMP library plugin has no build types, so the
            // mock engine is selected from AppConfig.useMockBackend at runtime.
            api(libs.ktor.client.mock)
            api(libs.kotlinx.serialization.json)
            implementation(libs.koin.core)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
    }
}
