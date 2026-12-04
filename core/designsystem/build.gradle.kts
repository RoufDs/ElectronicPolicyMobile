plugins {
    alias(libs.plugins.epolicy.kmpLibrary)
    alias(libs.plugins.epolicy.kmpCompose)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:resources"))
            api(project(":core:common"))
        }
        androidMain.dependencies {
            implementation(libs.androidx.core.ktx) // WindowCompat for StatusBarIcons
        }
    }
}
