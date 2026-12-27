plugins {
    alias(libs.plugins.reyaz.android.library.compose)
}

android {
    namespace = "com.reyaz.feature.settings"
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":core:location"))
}
