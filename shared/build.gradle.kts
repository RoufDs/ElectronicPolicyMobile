plugins {
    alias(libs.plugins.epolicy.kmpLibrary)
    alias(libs.plugins.epolicy.kmpCompose)
    alias(libs.plugins.kotlinSerialization)
}

// :shared is the umbrella module (the "composeApp" role in CLAUDE.md): Koin graph, RootComponent,
// App() and the iOS framework. It is the only module that depends on every feature.
kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared" // Swift keeps `import Shared`
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            // api: startTLife(AppConfig) is part of :shared's public API used by androidApp.
            api(project(":core:common"))
            implementation(project(":core:network"))
            implementation(project(":core:database"))
            implementation(project(":core:cache"))
            implementation(project(":core:mvi"))
            implementation(project(":core:lifecycle"))
            implementation(project(":core:security"))
            implementation(project(":core:media"))
            implementation(project(":core:navigation"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:resources"))
            implementation(project(":core:featureflag"))
            implementation(project(":feature:consent"))
            implementation(project(":feature:auth"))
            implementation(project(":feature:home"))
            implementation(project(":feature:policy"))
            implementation(project(":feature:notification"))
            implementation(project(":feature:claim"))
            implementation(project(":feature:change"))
            implementation(project(":feature:payment"))
            implementation(project(":feature:settings"))
            implementation(project(":feature:contact"))

            implementation(libs.koin.core)
            implementation(libs.decompose)
            implementation(libs.decompose.extensions.compose)
            implementation(libs.essenty.lifecycle.coroutines)
            implementation(libs.mvikotlin)
            implementation(libs.kotlinx.serialization.core)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.biometric)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
            implementation(libs.mvikotlin)
        }
    }
}
