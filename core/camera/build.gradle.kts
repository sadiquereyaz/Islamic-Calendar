plugins {
    alias(libs.plugins.reyaz.android.library.compose)
}

android {
    namespace = "com.reyaz.core.camera"
}

dependencies {
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
}
