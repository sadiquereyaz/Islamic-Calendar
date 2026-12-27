plugins {
    alias(libs.plugins.reyaz.android.feature)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.reyaz.feature.events"
}

dependencies {
    api(project(":core:reminders"))

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
}
