plugins {
    alias(libs.plugins.reyaz.android.feature)
}

android {
    namespace = "com.reyaz.feature.settings"
}

dependencies {
    implementation(project(":core:ui"))
}
