plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.ext.latex"

    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
    }

    // the LaTeX library reads its fonts and settings from its assets
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    api(project(":markwon-core"))
    api(project(":markwon-inline-parser"))

    api(libs.jlatexmathAndroid)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockito.core)
}
