plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.ext.tasklist"
}

dependencies {
    api(project(":markwon-core"))

    testImplementation(project(":markwon-test-span"))
    testImplementation(libs.commons.io)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
