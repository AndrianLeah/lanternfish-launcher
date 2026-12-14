plugins {
    id("launcher.android.library")
    id("launcher.android.compose")
    id("launcher.hilt")
}

dependencies {
    // FocusedAppState carries an Argb.
    api(project(":core:domain"))
    api(libs.coroutines.core)
    // Part of the API, so consumers compile without declaring them: FeatureEntry.Content is @Composable, and
    // FocusedAppState carries an Offset.
    api(platform(libs.compose.bom))
    api(libs.compose.runtime)
    api(libs.compose.ui.geometry)
}
