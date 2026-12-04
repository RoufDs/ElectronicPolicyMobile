plugins {
    alias(libs.plugins.epolicy.kmpLibrary)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(project(":core:security"))
            api(project(":core:database"))
            api(libs.essenty.lifecycle)
            implementation(libs.koin.core)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
    }
}
