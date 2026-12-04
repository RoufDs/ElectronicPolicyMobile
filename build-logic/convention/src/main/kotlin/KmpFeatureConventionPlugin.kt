import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/**
 * A feature module: KMP library + Compose + kotlinx.serialization, wired to the core modules a
 * feature may use. Features depend on core:* only (never on another feature).
 */
class KmpFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("epolicy.kmp.library")
            pluginManager.apply("epolicy.kmp.compose")
            pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

            extensions.configure<KotlinMultiplatformExtension> {
                sourceSets.getByName("commonMain").dependencies {
                    listOf(
                        ":core:common",
                        ":core:network",
                        ":core:mvi",
                        ":core:lifecycle",
                        ":core:security",
                        ":core:navigation",
                        ":core:designsystem",
                        ":core:resources",
                    ).forEach { implementation(project(it)) }

                    implementation(libs.lib("koin-core"))
                    implementation(libs.lib("mvikotlin"))
                    implementation(libs.lib("mvikotlin-extensions-coroutines"))
                    implementation(libs.lib("decompose"))
                    implementation(libs.lib("decompose-extensions-compose"))
                    implementation(libs.lib("essenty-lifecycle-coroutines"))
                    implementation(libs.lib("kotlinx-serialization-json"))
                    implementation(libs.lib("kotlinx-collections-immutable"))
                    implementation(libs.lib("ktor-client-core"))
                }
                sourceSets.getByName("commonTest").dependencies {
                    implementation(project(":core:testing"))
                    implementation(libs.lib("mvikotlin-main"))
                    implementation(libs.lib("ktor-client-mock"))
                }
            }
        }
    }
}
