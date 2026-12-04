plugins {
    alias(libs.plugins.epolicy.kmpFeature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:database"))
        }
    }
}
