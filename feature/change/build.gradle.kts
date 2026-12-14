plugins {
    alias(libs.plugins.epolicy.kmpFeature)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:media"))
        }
        commonTest.dependencies {
            // UnitOfWorkScope exposes SQLDelight types; the test fake of the unit of work needs them.
            implementation(project(":core:database"))
        }
    }
}
