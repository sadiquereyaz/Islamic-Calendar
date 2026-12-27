package com.reyaz.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/** An Android library with Compose UI: the feature modules and the core modules that draw something. */
class AndroidFeaturePlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(AndroidLibraryPlugin::class.java)
        extensions.configure<LibraryExtension> {
            configureCompose(this)
        }
    }
}
