import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * Base for every KMP module: android (AGP 9 KMP library) + iosArm64 + iosSimulatorArm64,
 * host tests so commonTest runs on the JVM, common test dependencies and quality tools.
 */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.multiplatform")
            pluginManager.apply("com.android.kotlin.multiplatform.library")
            pluginManager.apply("epolicy.quality")

            extensions.configure<KotlinMultiplatformExtension> {
                iosArm64()
                iosSimulatorArm64()

                targets.withType<KotlinMultiplatformAndroidLibraryTarget>().configureEach {
                    namespace = androidNamespace()
                    compileSdk = libs.versionInt("android-compileSdk")
                    minSdk = libs.versionInt("android-minSdk")
                    compilerOptions {
                        jvmTarget.set(JvmTarget.JVM_11)
                    }
                    // Called once here so commonTest runs as JVM host tests (the only tests runnable on Windows).
                    withHostTest {}
                }

                sourceSets.getByName("commonMain").dependencies {
                    implementation(libs.lib("kotlinx-coroutines-core"))
                }
                sourceSets.getByName("androidMain").dependencies {
                    implementation(libs.lib("kotlinx-coroutines-android"))
                }
                sourceSets.getByName("commonTest").dependencies {
                    implementation(libs.lib("kotlin-test"))
                    implementation(libs.lib("kotlinx-coroutines-test"))
                    implementation(libs.lib("turbine"))
                }
                // Test-only coroutine APIs (advanceUntilIdle, setMain, ...) without per-file opt-ins.
                sourceSets.matching { it.name.endsWith("Test") }.configureEach {
                    languageSettings.optIn("kotlinx.coroutines.ExperimentalCoroutinesApi")
                }
            }

            // KGP's allTests does not include the AGP 9 android host-test task; wire it in so
            // `./gradlew allTests` runs commonTest on Windows too.
            tasks.matching { it.name == "allTests" }.configureEach {
                dependsOn(tasks.matching { it.name == "testAndroidHostTest" })
            }
        }
    }
}
