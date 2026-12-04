import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jlleitschuh.gradle.ktlint.KtlintExtension

/** detekt (code smells) + ktlint (formatting). Generated sources under build/ are excluded. */
class QualityConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            pluginManager.apply("dev.detekt")
            pluginManager.apply("org.jlleitschuh.gradle.ktlint")

            extensions.configure<DetektExtension> {
                buildUponDefaultConfig.set(true)
                parallel.set(true)
                config.setFrom(rootProject.file("config/detekt/detekt.yml"))
                // The plain `detekt` task defaults to src/main/kotlin only, which is empty in KMP modules.
                source.setFrom(
                    listOf(
                        "src/commonMain/kotlin",
                        "src/commonTest/kotlin",
                        "src/androidMain/kotlin",
                        "src/androidHostTest/kotlin",
                        "src/iosMain/kotlin",
                        "src/iosTest/kotlin",
                        "src/main/kotlin",
                        "src/test/kotlin",
                    ).map { file(it) },
                )
            }
            tasks.withType<Detekt>().configureEach {
                exclude { it.file.invariantSeparatorsPath.contains("/build/") }
            }

            extensions.configure<KtlintExtension> {
                version.set(libs.version("ktlint"))
                filter {
                    exclude { it.file.invariantSeparatorsPath.contains("/build/") }
                }
            }
        }
    }
}
