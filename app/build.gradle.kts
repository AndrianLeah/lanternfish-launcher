plugins {
    id("launcher.android.application")
    id("launcher.android.compose")
    id("launcher.hilt")
}

val taggedVersion = providers.gradleProperty("lanternfish.version").orNull
val launcherVersion = taggedVersion ?: "0.1.0"
val versionParts = Regex("""(0|[1-9][0-9]*)\.([0-9]|[1-9][0-9])\.([0-9]|[1-9][0-9])""")
    .matchEntire(launcherVersion)
    ?: error("lanternfish.version must be X.Y.Z with minor and patch below 100")
val (major, minor, patch) = versionParts.destructured
val majorVersion = major.toIntOrNull() ?: error("lanternfish.version major is too large")
val launcherVersionCode = majorVersion * 10_000L + minor.toInt() * 100 + patch.toInt()
require(launcherVersionCode in 1..Int.MAX_VALUE.toLong()) { "lanternfish.version is outside the Android version code range" }

val releaseStore = providers.environmentVariable("LANTERNFISH_KEYSTORE").orNull?.takeIf { it.isNotBlank() }
val releasePassword = providers.environmentVariable("LANTERNFISH_STORE_PASSWORD").orNull?.takeIf { it.isNotBlank() }
val hasReleaseKey = releaseStore != null && releasePassword != null
require(hasReleaseKey || (taggedVersion == null && releaseStore == null && releasePassword == null)) {
    "Set both LANTERNFISH_KEYSTORE and LANTERNFISH_STORE_PASSWORD to sign a release"
}

android {
    defaultConfig {
        applicationId = "io.github.andrianleah.lanternfish"
        versionCode = launcherVersionCode.toInt()
        versionName = launcherVersion
    }
    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = file(checkNotNull(releaseStore))
                storeType = "PKCS12"
                storePassword = releasePassword
                keyAlias = "lanternfish-launcher"
                keyPassword = releasePassword
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName(if (hasReleaseKey) "release" else "debug")
        }
    }
}

if (!hasReleaseKey) {
    tasks.matching { it.name == "assembleRelease" }.configureEach {
        doLast { logger.warn("Lanternfish Launcher release APK uses the debug key. Use it for local testing only.") }
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":core:data"))
    implementation(project(":core:update"))
    implementation(project(":core:report"))
    implementation(project(":core:navigation"))
    implementation(project(":feature:home"))
    implementation(project(":feature:apps"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:screensaver"))
    implementation(project(":feature:background"))
    implementation(project(":feature:report"))
    implementation(libs.core.ktx)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.tv.material)
    implementation(libs.coroutines.android)

    testImplementation(project(":core:testing"))
    testImplementation(libs.coroutines.test)
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
}
