plugins {
    alias(libs.plugins.reyaz.android.application)
}

android {
    namespace = "com.reyaz.namaztime"

    defaultConfig {
        applicationId = "com.reyaz.namaztime"
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        debug {
            manifestPlaceholders["appLabel"] = "Namaz Time Debug"
        }
    }
}

dependencies {
    implementation(project(":feature:prayer-times"))
    implementation(project(":feature:qibla"))
    implementation(project(":feature:settings"))
    implementation(project(":core:location"))
    implementation(project(":core:reminders"))
    implementation(project(":core:sensors"))
    implementation(project(":core:ui"))
    implementation(libs.androidx.datastore.preferences)
}
