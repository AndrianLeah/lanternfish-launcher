plugins {
    id("launcher.android.feature")
}

dependencies {
    implementation(project(":core:report"))
    implementation(project(":core:update"))
    // The permission launcher of the Screensaver section, and Back through the dispatcher.
    implementation(libs.activity.compose)
}
