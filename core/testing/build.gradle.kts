plugins {
    id("launcher.android.library")
}

dependencies {
    api(project(":core:data"))
    api(project(":core:domain"))
    api(project(":core:navigation"))
    // For FakeLauncherUpdates: the tests that use it have the module, and the others stay without its receivers.
    compileOnly(project(":core:update"))
    api(libs.coroutines.core)
}
