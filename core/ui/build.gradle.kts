plugins {
    id("launcher.android.library")
    id("launcher.android.compose")
}

dependencies {
    api(project(":core:designsystem"))
    implementation(libs.coroutines.core)
    implementation(libs.activity.compose)
    testImplementation(libs.coroutines.test)
}
