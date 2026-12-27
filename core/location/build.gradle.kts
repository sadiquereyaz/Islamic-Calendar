plugins {
    alias(libs.plugins.reyaz.android.feature)
}

android {
    namespace = "com.reyaz.core.location"
}

dependencies {
    implementation(libs.androidx.datastore.preferences)
}
