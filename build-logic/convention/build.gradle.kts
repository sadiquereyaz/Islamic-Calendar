plugins {
    `kotlin-dsl`
}

group = "com.reyaz.buildlogic"

// The root build puts these plugins on the classpath, so they are only needed to compile here.
dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.gradle.plugin)
    compileOnly(libs.compose.compiler.gradle.plugin)
}

gradlePlugin {
    plugins {
        register("androidLibrary") {
            id = "reyaz.android.library"
            implementationClass = "com.reyaz.buildlogic.AndroidLibraryPlugin"
        }
        register("androidLibraryCompose") {
            id = "reyaz.android.library.compose"
            implementationClass = "com.reyaz.buildlogic.AndroidLibraryComposePlugin"
        }
        register("androidFeature") {
            id = "reyaz.android.feature"
            implementationClass = "com.reyaz.buildlogic.AndroidFeaturePlugin"
        }
        register("androidApplication") {
            id = "reyaz.android.application"
            implementationClass = "com.reyaz.buildlogic.AndroidApplicationPlugin"
        }
    }
}
