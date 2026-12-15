plugins {
    id("launcher.android.library")
    id("launcher.hilt")
}

android {
    buildFeatures.buildConfig = true
    defaultConfig {
        buildConfigField("String", "LAUNCHER_RELEASE", "\"https://api.github.com/repos/AndrianLeah/lanternfish-launcher/releases/latest\"")
        buildConfigField("String", "PACK_RELEASE", "\"https://api.github.com/repos/AndrianLeah/lanternfish-icon-pack/releases/latest\"")
    }
    buildTypes {
        debug {
            // Where a debug build looks for the launcher's releases, to try an update from a local server.
            providers.gradleProperty("lanternfish.releases").orNull?.let { buildConfigField("String", "LAUNCHER_RELEASE", "\"$it\"") }
        }
    }
}

dependencies {
    // The stores, the process-wide scope and the settings.
    implementation(project(":core:data"))
    api(project(":core:domain"))
    api(libs.coroutines.core)
    implementation(libs.core.ktx)
    implementation(libs.coroutines.android)

    testImplementation(project(":core:testing"))
    testImplementation(libs.coroutines.test)
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
}
