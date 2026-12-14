plugins {
    id("launcher.jvm.library")
}

dependencies {
    implementation(libs.coroutines.core)
    api(libs.datastore.preferences.core)
    testImplementation(libs.coroutines.test)
}
