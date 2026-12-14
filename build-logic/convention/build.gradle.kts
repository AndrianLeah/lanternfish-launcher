plugins {
    `kotlin-dsl`
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)

    testImplementation(libs.junit)
}

tasks.test {
    useJUnit()
    // The localization check reads the modules' sources: they are inputs, so that a change to them reruns it.
    inputs.files(fileTree(rootDir.parentFile) { include("app/src/**", "core/*/src/**", "feature/*/src/**") })
        .withPropertyName("moduleSources")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = "launcher.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = "launcher.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("androidCompose") {
            id = "launcher.android.compose"
            implementationClass = "AndroidComposeConventionPlugin"
        }
        register("hilt") {
            id = "launcher.hilt"
            implementationClass = "HiltConventionPlugin"
        }
        register("androidFeature") {
            id = "launcher.android.feature"
            implementationClass = "AndroidFeatureConventionPlugin"
        }
        register("jvmLibrary") {
            id = "launcher.jvm.library"
            implementationClass = "JvmLibraryConventionPlugin"
        }
    }
}
