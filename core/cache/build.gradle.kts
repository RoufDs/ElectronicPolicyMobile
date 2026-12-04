plugins {
    alias(libs.plugins.epolicy.kmpLibrary)
}

kotlin {
    compilerOptions {
        optIn.add("org.mobilenativefoundation.store.core5.ExperimentalStoreApi")
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(libs.store5)
        }
    }
}
