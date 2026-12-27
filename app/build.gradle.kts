plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.serialization)
}

android {
    namespace = "com.reyaz.islamiccalendar"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.reyaz.islamiccalendar"
        minSdk = 24
        targetSdk = 36
        versionCode = 5
        versionName = "2.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Release signing reads its secrets from ~/.gradle/gradle.properties (never this repo):
    //   ISLAMIC_CALENDAR_STORE_FILE=/absolute/path/to/islamic_calendar_key.jks
    //   ISLAMIC_CALENDAR_STORE_PASSWORD=...
    //   ISLAMIC_CALENDAR_KEY_ALIAS=...
    //   ISLAMIC_CALENDAR_KEY_PASSWORD=...
    // Without them the release build is left unsigned.
    val releaseStoreFile = providers.gradleProperty("ISLAMIC_CALENDAR_STORE_FILE").orNull
    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = providers.gradleProperty("ISLAMIC_CALENDAR_STORE_PASSWORD").get()
                keyAlias = providers.gradleProperty("ISLAMIC_CALENDAR_KEY_ALIAS").get()
                keyPassword = providers.gradleProperty("ISLAMIC_CALENDAR_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        // kotlinx-datetime needs java.time, which Android 7 (API 24 and 25) does not have.
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

dependencies {
    implementation(project(":feature:prayer-times"))
    implementation(project(":feature:qibla"))
    implementation(project(":core:reminders"))
    implementation(project(":feature:events"))


    coreLibraryDesugaring(libs.desugar.jdk.libs)
    implementation(libs.androidx.core.ktx)
    // Per-app language, stored for the user on Android 12 and older
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.datastore.core.android)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)

    // OkHttp for network requests
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.retrofit)


    // Coroutines for asynchronous tasks
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)

    // datastore
    implementation(libs.androidx.datastore.preferences)

    // koin
    //you can use BOM-version to manage all Koin library versions. When using the BOM in your app, you don't need to add any version to the Koin library dependencies themselves. When you update the BOM version, all the libraries that you're using are automatically updated to their new versions.
    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.android)
    implementation(libs.koin.core.coroutines)

    //implementation("io.insert-koin:koin-androidx-startup")
    implementation(libs.koin.androidx.compose)
    implementation(libs.koin.androidx.compose.navigation)

    // ViewModel and Navigation
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    // extended icon
//    implementation(libs.androidx.material.icons.extended)

    // worker
//    implementation(libs.androidx.work.runtime.ktx)
    // koin-Jetpack WorkManager
//    implementation(libs.koin.androidx.workmanager)

    // splash
//    implementation(libs.androidx.core.splashscreen)
    // date and time
    implementation(libs.kotlinx.datetime)

    // room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.kotlinx.serialization.json)

}