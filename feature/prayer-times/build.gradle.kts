plugins {
    alias(libs.plugins.reyaz.android.feature)
}

android {
    namespace = "com.reyaz.feature.prayertimes"
}

dependencies {
    api(project(":core:location"))
    api(project(":core:reminders"))
    implementation(libs.androidx.datastore.preferences)
}
