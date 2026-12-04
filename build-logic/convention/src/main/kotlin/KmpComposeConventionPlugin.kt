import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.resources.ResourcesExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** Compose Multiplatform UI dependencies. Modules without composeResources generate no `Res` class. */
class KmpComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("org.jetbrains.compose")
            pluginManager.apply("org.jetbrains.kotlin.plugin.compose")

            extensions.configure<KotlinMultiplatformExtension> {
                sourceSets.getByName("commonMain").dependencies {
                    implementation(libs.lib("compose-runtime"))
                    implementation(libs.lib("compose-foundation"))
                    implementation(libs.lib("compose-material3"))
                    implementation(libs.lib("compose-ui"))
                    implementation(libs.lib("compose-components-resources"))
                    implementation(libs.lib("compose-uiToolingPreview"))
                }
            }

            extensions.configure<ComposeExtension> {
                (this as ExtensionAware).extensions.configure<ResourcesExtension> {
                    // core:resources overrides this; every other module uses core:resources' public Res.
                    generateResClass = ResourcesExtension.ResourceClassGeneration.Never
                }
            }

            dependencies.add("androidRuntimeClasspath", libs.lib("compose-uiTooling"))
        }
    }
}
