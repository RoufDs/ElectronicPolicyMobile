import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.TestExecutable

plugins {
    alias(libs.plugins.epolicy.kmpLibrary)
    alias(libs.plugins.sqldelight)
}

kotlin {
    // linkSqlite = false keeps -lsqlite3 off the app (SQLCipher must be the only sqlite on iOS),
    // but iOS *test* executables still need some sqlite to link.
    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.withType<TestExecutable>().configureEach {
            linkerOpts("-lsqlite3")
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(project(":core:security"))
            implementation(libs.sqldelight.coroutines)
            implementation(libs.koin.core)
        }
        androidMain.dependencies {
            implementation(libs.sqldelight.android.driver)
            implementation(libs.sqlcipher.android)
            implementation(libs.androidx.sqlite)
        }
        iosMain.dependencies {
            implementation(libs.sqldelight.native.driver)
        }
        commonTest.dependencies {
            implementation(project(":core:testing"))
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.sqldelight.sqlite.driver)
        }
    }
}

sqldelight {
    linkSqlite = false // extension level, not inside create {}
    databases {
        create("TLifeDatabase") {
            packageName.set("org.tlife.electronicpolicy.core.database")
            dialect(libs.sqldelight.dialect.sqlite338)
        }
    }
}
