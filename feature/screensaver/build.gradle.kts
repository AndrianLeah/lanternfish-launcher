plugins {
    id("launcher.android.feature")
}

dependencies {
    implementation(project(":core:report"))
    // ScreensaverActivity's setContent.
    implementation(libs.activity.compose)

    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
}
