plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.ext.strikethrough"
}

dependencies {
    api(project(":markwon-core"))

    api(libs.commonmarkExtGfmStrikethrough)

    // NB! ix-java dependency to be used in tests
    testImplementation(libs.ixjava)

    testImplementation(project(":markwon-test-span"))
    testImplementation(libs.junit)
    testImplementation(libs.mockito.core)
    testImplementation(libs.robolectric)
}
