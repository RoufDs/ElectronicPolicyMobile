plugins {
    alias(libs.plugins.epolicy.kmpLibrary)
}

// Fakes and helpers shared by every module's commonTest. Never a dependency of production code.
kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(project(":core:security"))
            api(project(":core:network"))
            api(project(":core:media"))
            api(libs.kotlinx.coroutines.test)
            api(libs.ktor.client.mock)
            implementation(libs.ktor.client.contentNegotiation)
            implementation(libs.ktor.serialization.kotlinxJson)
            api(libs.mvikotlin)
            api(libs.mvikotlin.main)
            implementation(libs.kotlin.test)
        }
    }
}
