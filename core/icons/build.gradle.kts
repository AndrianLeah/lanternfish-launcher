plugins {
    id("launcher.android.library")
    // No composable here: the plugin marks IconSource as stable, so that what draws an icon is skipped while it is the same.
    id("launcher.android.compose")
}

dependencies {
    // ImageBitmap and ImageVector are part of IconSource.
    api(platform(libs.compose.bom))
    api(libs.compose.ui)
}
