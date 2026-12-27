plugins {
    alias(libs.plugins.reyaz.android.application)
}

android {
    namespace = "com.reyaz.qibla"

    defaultConfig {
        applicationId = "com.reyaz.qibla"
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        debug {
            manifestPlaceholders["appLabel"] = "Qibla Debug"
        }
    }
}

dependencies {
    implementation(project(":feature:qibla"))
    implementation(project(":feature:settings"))
    implementation(project(":core:camera"))
    implementation(project(":core:location"))
    implementation(project(":core:sensors"))
    implementation(project(":core:ui"))
}
