import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** A `feature:*` module: an Android library with Compose and Hilt, wired to the shared core modules. */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("launcher.android.library")
        pluginManager.apply("launcher.android.compose")
        pluginManager.apply("launcher.hilt")
        dependencies {
            add("implementation", project(":core:navigation"))
            add("implementation", project(":core:designsystem"))
            add("implementation", project(":core:ui"))
            add("implementation", project(":core:data"))
            // The screens' text and surfaces; the design system keeps tv-material to itself.
            add("implementation", libs.findLibrary("tv-material").get())
            add("implementation", libs.findLibrary("hilt-navigation-compose").get())
            add("implementation", libs.findLibrary("lifecycle-viewmodel-compose").get())
            add("implementation", libs.findLibrary("lifecycle-runtime-compose").get())
            add("testImplementation", project(":core:testing"))
            add("testImplementation", platform(libs.findLibrary("compose-bom").get()))
            add("testImplementation", libs.findLibrary("compose-ui-test-junit4").get())
            add("debugImplementation", libs.findLibrary("compose-ui-test-manifest").get())
            add("testImplementation", libs.findLibrary("coroutines-test").get())
        }
        afterEvaluate { checkNoFeatureDependencies() }
    }
}
