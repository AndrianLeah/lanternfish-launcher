plugins {
    id("launcher.android.feature")
}

dependencies {
    implementation(project(":core:report"))
    // BackHandler.
    implementation(libs.activity.compose)
}
