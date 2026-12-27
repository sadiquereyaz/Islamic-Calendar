plugins {
    alias(libs.plugins.reyaz.android.feature)
}

android {
    namespace = "com.reyaz.core.ui"
}

dependencies {
    implementation(libs.androidx.appcompat)
}
