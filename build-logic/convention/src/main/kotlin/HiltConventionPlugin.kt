import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

/** Hilt with KSP. Apply after the module's Android plugin. */
class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.google.devtools.ksp")
        pluginManager.apply("com.google.dagger.hilt.android")
        dependencies {
            add("implementation", libs.findLibrary("hilt-android").get())
            add("ksp", libs.findLibrary("hilt-compiler").get())
            // Hilt 2.61 reads Kotlin metadata with kotlin-metadata-jvm 2.4, which refuses classes Kotlin 2.5 compiled.
            // Wherever Hilt's compiler runs, the reader that matches the compiler replaces it; a constraint adds nothing
            // where it doesn't. Drop it once Hilt brings a new enough one.
            constraints {
                add("ksp", libs.findLibrary("kotlin-metadata-jvm").get())
                add("kspTest", libs.findLibrary("kotlin-metadata-jvm").get())
            }
        }
    }
}
