plugins {
    id("launcher.android.library")
}

dependencies {
    api(project(":core:data"))
    api(project(":core:domain"))
    api(project(":core:navigation"))
    // For FakeLauncherUpdates: the tests that use it have the module, and the others stay without its receivers.
    compileOnly(project(":core:update"))
    // For FakeReports and scan, in the same way.
    compileOnly(project(":core:report"))
    compileOnly(libs.zxing.core)
    // For BackKeys: the modules whose tests drive a screen have both.
    compileOnly(platform(libs.compose.bom))
    compileOnly(libs.compose.ui.test.junit4)
    compileOnly(libs.activity.compose)
    api(libs.coroutines.core)
}
