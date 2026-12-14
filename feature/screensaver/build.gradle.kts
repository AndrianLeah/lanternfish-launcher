plugins {
    id("launcher.android.feature")
}

dependencies {
    // ScreensaverActivity's setContent.
    implementation(libs.activity.compose)

    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
}
