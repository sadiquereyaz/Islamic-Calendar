plugins {
    alias(libs.plugins.reyaz.android.feature)
}

android {
    namespace = "com.reyaz.feature.qibla"
}

dependencies {
    api(project(":core:location"))
    api(project(":core:sensors"))
    implementation(libs.lottie.compose)
}
