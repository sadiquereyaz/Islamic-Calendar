plugins {
    alias(libs.plugins.reyaz.android.library.compose)
}

android {
    namespace = "com.reyaz.core.ui"
}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.material.ripple)
}
