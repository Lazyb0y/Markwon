plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.editor"
}

dependencies {
    api(project(":markwon-core"))

    testImplementation(project(":markwon-test-span"))
    testImplementation(project(":markwon-ext-strikethrough"))
    testImplementation(libs.commons.io)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockito.core)
}
