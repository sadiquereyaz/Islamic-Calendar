package com.reyaz.buildlogic

import org.gradle.api.Plugin
import org.gradle.api.Project

/** A Compose library that also offers Koin modules: the feature modules, and core modules with view models. */
class AndroidFeaturePlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(AndroidLibraryComposePlugin::class.java)
        configureKoin()
    }
}
