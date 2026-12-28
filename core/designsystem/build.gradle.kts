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
    api(project(":core:icons"))
    implementation(libs.tv.material)
    // Material 3 Expressive: the theme's colour roles, type scale, shapes and motion, and the shapes an app's icon takes.
    api(libs.compose.material3)
    // Its version comes from the Compose BOM, which modules using the design system without Compose lack.
    api(platform(libs.compose.bom))
    implementation(libs.activity.compose)
    // Canvas.withTranslation and friends, for the start's picture.
    implementation(libs.core.ktx)
    // The code of a report, for a phone to scan.
    implementation(libs.zxing.core)
    testImplementation(project(":core:testing"))
    testImplementation(libs.coroutines.test)
}
