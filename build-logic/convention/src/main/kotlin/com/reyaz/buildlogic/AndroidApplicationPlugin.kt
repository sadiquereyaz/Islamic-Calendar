package com.reyaz.buildlogic

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/** An app: Compose, shrunk release builds, and release signing. Each app sets its own ids and version. */
class AndroidApplicationPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        pluginManager.apply("org.jetbrains.kotlin.android")
        extensions.configure<ApplicationExtension> {
            configureAndroid(this)
            configureCompose(this)
            configureKoin()
            defaultConfig.targetSdk = TARGET_SDK
            buildFeatures.buildConfig = true
            // kotlinx-datetime needs java.time, which Android 7 (API 24 and 25) does not have.
            compileOptions.isCoreLibraryDesugaringEnabled = true
            configureDebug(this)
            configureRelease(this)
        }
        dependencies {
            add("coreLibraryDesugaring", lib("desugar-jdk-libs"))
            // Per-app language, stored for the user on Android 12 and older
            add("implementation", lib("androidx-appcompat"))
        }
    }

    /**
     * Debug builds get their own id, so they install beside the app from the Play Store with their
     * own data. Manifests use ${appLabel} as the launcher name: the translated app_name, unless
     * the app gives its debug build another one.
     */
    private fun configureDebug(android: ApplicationExtension) {
        android.defaultConfig.manifestPlaceholders["appLabel"] = "@string/app_name"
        android.buildTypes.getByName("debug").apply {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    /**
     * Release signing reads its secrets from ~/.gradle/gradle.properties (never this repo):
     *   ISLAMIC_CALENDAR_STORE_FILE=/absolute/path/to/islamic_calendar_key.jks
     *   ISLAMIC_CALENDAR_STORE_PASSWORD=...
     *   ISLAMIC_CALENDAR_KEY_ALIAS=...
     *   ISLAMIC_CALENDAR_KEY_PASSWORD=...
     * Without them the release build is left unsigned.
     */
    private fun Project.configureRelease(android: ApplicationExtension) {
        fun secret(name: String) = providers.gradleProperty("ISLAMIC_CALENDAR_$name")
        val releaseStoreFile = secret("STORE_FILE").orNull
        val release = android.buildTypes.getByName("release")
        if (releaseStoreFile != null) {
            release.signingConfig = android.signingConfigs.create("release").apply {
                storeFile = file(releaseStoreFile)
                storePassword = secret("STORE_PASSWORD").get()
                keyAlias = secret("KEY_ALIAS").get()
                keyPassword = secret("KEY_PASSWORD").get()
            }
        }
        release.isMinifyEnabled = true
        release.isShrinkResources = true
        release.proguardFiles(
            android.getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro"
        )
    }
}
