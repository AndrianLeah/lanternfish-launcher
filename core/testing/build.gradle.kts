plugins {
    id("launcher.android.library")
}

dependencies {
    api(project(":core:data"))
    api(project(":core:domain"))
    api(project(":core:navigation"))
    api(libs.coroutines.core)
}
