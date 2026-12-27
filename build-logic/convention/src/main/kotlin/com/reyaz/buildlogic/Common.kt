package com.reyaz.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.VersionCatalog
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension

internal const val COMPILE_SDK = 36
internal const val MIN_SDK = 24
internal const val TARGET_SDK = 36

private val Project.catalog: VersionCatalog
    get() = extensions.getByType<VersionCatalogsExtension>().named("libs")

internal fun Project.lib(alias: String): Provider<MinimalExternalModuleDependency> =
    catalog.findLibrary(alias).orElseThrow { IllegalStateException("No library '$alias' in libs.versions.toml") }

/** SDK levels and the Java and Kotlin targets, the same in every module. */
internal fun Project.configureAndroid(android: CommonExtension<*, *, *, *, *, *>) {
    android.compileSdk = COMPILE_SDK
    android.defaultConfig.minSdk = MIN_SDK
    android.compileOptions.sourceCompatibility = JavaVersion.VERSION_11
    android.compileOptions.targetCompatibility = JavaVersion.VERSION_11
    extensions.configure<KotlinAndroidProjectExtension> {
        compilerOptions.jvmTarget.set(JvmTarget.JVM_11)
    }
    dependencies {
        add("testImplementation", lib("junit"))
    }
}

/** Compose with Material 3 and view models. */
internal fun Project.configureCompose(android: CommonExtension<*, *, *, *, *, *>) {
    pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
    android.buildFeatures.compose = true
    dependencies {
        add("implementation", lib("androidx-core-ktx"))
        add("implementation", platform(lib("androidx-compose-bom")))
        add("implementation", lib("androidx-ui"))
        add("implementation", lib("androidx-material3"))
        add("implementation", lib("androidx-activity-compose"))
        add("implementation", lib("androidx-lifecycle-viewmodel-compose"))
        add("implementation", lib("androidx-lifecycle-runtime-compose"))
        add("implementation", lib("kotlinx-coroutines-android"))
        add("debugImplementation", lib("androidx-ui-tooling"))
    }
}

internal fun Project.configureKoin() {
    dependencies {
        add("implementation", platform(lib("koin-bom")))
        add("implementation", lib("koin-android"))
        add("implementation", lib("koin-androidx-compose"))
    }
}
