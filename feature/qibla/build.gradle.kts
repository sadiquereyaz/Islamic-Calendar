plugins {
    alias(libs.plugins.reyaz.android.feature)
}

android {
    namespace = "com.reyaz.feature.qibla"
}

dependencies {
    api(project(":core:location"))
    implementation(libs.lottie.compose)
}
