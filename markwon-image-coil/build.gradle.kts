import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.image.coil"
}

// apps compiled with Kotlin 2.0 or newer can read this module's Kotlin metadata, and its code uses
//  only the kotlin-stdlib 2.0 API
kotlin {
    compilerOptions {
        languageVersion.set(KotlinVersion.KOTLIN_2_0)
        apiVersion.set(KotlinVersion.KOTLIN_2_0)
    }
}

dependencies {
    api(project(":markwon-core"))

    // coil-core is the api dependency; the coil artifact with the singleton image loader is
    //  needed only for CoilImagesPlugin.create(Context)
    api(libs.coilCore)
    compileOnly(libs.coil)

    // the module's own Kotlin code needs kotlin-stdlib 2.0 (Coil itself brings a newer one)
    implementation(libs.kotlin.stdlibForLibraries)

    // a Java test, so Java callers keep compiling against the Kotlin code
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
