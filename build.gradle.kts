// Plugin versions live here once; module builds come from the convention plugins in build-logic/.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}

// `gradlew test` runs the build logic's tests too: they check that a feature cannot depend on another.
// It also runs Android lint over the app and every module it depends on, so an API-level mistake fails it.
tasks.register("test") {
    dependsOn(gradle.includedBuild("build-logic").task(":convention:test"))
    dependsOn(":app:lintDebug")
}
