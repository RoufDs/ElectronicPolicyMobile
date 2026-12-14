plugins {
    alias(libs.plugins.epolicy.kmpLibrary)
    alias(libs.plugins.epolicy.kmpCompose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:resources"))
            api(project(":core:common"))
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor3)
            implementation(libs.qrcode.kotlin)
        }
        androidMain.dependencies {
            implementation(libs.androidx.core.ktx) // WindowCompat for StatusBarIcons
        }
    }
}
