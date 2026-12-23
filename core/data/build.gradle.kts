plugins {
    id("launcher.android.library")
    id("launcher.hilt")
}

dependencies {
    api(project(":core:domain"))
    // IconSource is part of AppIcons.
    api(project(":core:icons"))
    // The interface icons and the system-apps table (system_icons.json) live there.
    implementation(project(":core:designsystem"))
    api(libs.coroutines.core)
    implementation(libs.core.ktx)
    implementation(libs.coroutines.android)
    implementation(libs.palette.ktx)

    testImplementation(project(":core:testing"))
    testImplementation(libs.coroutines.test)
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
}
