plugins {
    alias(libs.plugins.epolicy.kmpLibrary)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(project(":core:lifecycle"))
            api(libs.mvikotlin)
            api(libs.mvikotlin.extensions.coroutines)
            api(libs.essenty.lifecycle.coroutines)
            implementation(libs.mvikotlin.main)
            implementation(libs.mvikotlin.logging)
            implementation(libs.koin.core)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
