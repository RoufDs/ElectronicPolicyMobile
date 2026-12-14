plugins {
    alias(libs.plugins.epolicy.kmpFeature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:database"))
            implementation(project(":core:cache"))
            implementation(libs.sqldelight.coroutines)
            implementation(libs.store5)
        }
    }
}
