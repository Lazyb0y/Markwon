plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.simple.ext"
}

dependencies {
    api(project(":markwon-core"))

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockito.core)
}
