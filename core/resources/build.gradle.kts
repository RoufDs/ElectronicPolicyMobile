plugins {
    alias(libs.plugins.epolicy.kmpLibrary)
    alias(libs.plugins.epolicy.kmpCompose)
}

kotlin {
    android {
        // REQUIRED: composeResources (strings, fonts) are packaged as Android assets only when enabled.
        androidResources {
            enable = true
        }
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(libs.compose.components.resources)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "org.tlife.electronicpolicy.core.resources"
    generateResClass = always
}
