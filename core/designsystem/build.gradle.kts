plugins {
    id("launcher.android.library")
    id("launcher.android.compose")
}

android {
    // Kept explicit: the path-derived namespace would be ...core.designsystem and change R.
    namespace = "io.github.andrianleah.lanternfish.designsystem"
}

dependencies {
    api(project(":core:domain"))
    implementation(libs.tv.material)
    // Material 3 Expressive: the theme's colour roles, type scale, shapes and motion, and the shapes an app's icon takes.
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    testImplementation(libs.coroutines.test)
}
