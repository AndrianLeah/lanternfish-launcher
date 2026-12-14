import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.jvm.JvmTargetValidationMode
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

class JvmLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        configureKotlin()
        // A JVM module has no minSdk for lint to check, and the code in it runs on Android 11. Compiling against the
        // Java 8 API only (Android 11 supports it, java.time included) makes a newer Java API fail the build. The
        // module has no Java sources, so the Java task's own target (21, which Jetpack DataStore's Java 11 runtime
        // needs for dependency resolution) is not checked against Kotlin's.
        extensions.configure<KotlinJvmProjectExtension> {
            compilerOptions {
                jvmTarget.set(JvmTarget.JVM_1_8)
                freeCompilerArgs.add("-Xjdk-release=1.8")
            }
        }
        tasks.withType<KotlinCompile>().configureEach {
            jvmTargetValidationMode.set(JvmTargetValidationMode.IGNORE)
        }
        dependencies {
            add("testImplementation", libs.findLibrary("junit").get())
        }
    }
}
