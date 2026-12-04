plugins {
    `kotlin-dsl`
}

// declared here, like the main build does, so CI's mirror script can add its mirror in front
repositories {
    google()
    mavenCentral()
}

dependencies {
    // only the API: the project's build adds the Android Gradle plugin itself
    compileOnly(libs.android.gradleApi)
    // the public API dumps run abi-tools in a worker, with its own classpath
    compileOnly(libs.kotlin.abiToolsApi)
}

gradlePlugin {
    plugins {
        register("androidLibrary") {
            id = "markwon.android.library"
            implementationClass = "MarkwonAndroidLibraryPlugin"
        }
    }
}
