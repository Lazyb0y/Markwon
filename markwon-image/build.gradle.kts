plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.image"
}

dependencies {
    api(project(":markwon-core"))

    compileOnly(libs.androidGifDrawable)
    compileOnly(libs.androidsvg)
    compileOnly(libs.okhttp)

    testImplementation(project(":markwon-test-span"))
    testImplementation(libs.commons.io)
    testImplementation(libs.androidsvg)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockito.core)
}
