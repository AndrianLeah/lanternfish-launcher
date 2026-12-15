import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        extensions.configure<ApplicationExtension> {
            namespace = launcherNamespace()
            compileSdk {
                version = release(LauncherBuild.COMPILE_SDK) { minorApiLevel = LauncherBuild.COMPILE_SDK_MINOR }
            }
            defaultConfig {
                minSdk = LauncherBuild.MIN_SDK
                targetSdk = LauncherBuild.TARGET_SDK
                testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
            }
            testOptions.unitTests.isIncludeAndroidResources = true
            androidResources {
                // English and the launcher's translations only: libraries' other languages stay out.
                localeFilters += listOf("en", "it", "de", "es", "fr", "pt", "nl", "pl", "ru", "tr", "ja", "ko", "zh-rCN")
            }
            // Lint the library and feature modules this app depends on; an error fails the build.
            lint {
                checkDependencies = true
                abortOnError = true
                lintConfig = target.rootProject.file("lint.xml")
                // Text formatted with the device's locale could put a German date next to English text.
                error += "DefaultLocale"
            }
        }
        configureKotlin()
        dependencies {
            add("testImplementation", libs.findLibrary("junit").get())
            add("testImplementation", libs.findLibrary("robolectric").get())
            add("testImplementation", libs.findLibrary("androidx-test-core").get())
        }
    }
}
