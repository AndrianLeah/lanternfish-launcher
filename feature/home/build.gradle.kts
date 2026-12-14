plugins {
    id("launcher.android.feature")
}

dependencies {
    // Back arrives on the activity's dispatcher on Android 16, not as a key.
    implementation(libs.activity.compose)
}
