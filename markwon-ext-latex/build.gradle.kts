plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.ext.latex"
}

dependencies {
    api(project(":markwon-core"))
    api(project(":markwon-inline-parser"))

    api(libs.jlatexmathAndroid)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockito.core)
}
