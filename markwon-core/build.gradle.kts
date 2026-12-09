plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon"
}

dependencies {
    api(libs.androidx.annotation)
    api(libs.commonmark)

    // @since 4.1.0 to allow PrecomputedTextSetterCompat
    // note that this dependency must be added on a client side explicitly
    compileOnly(libs.androidx.core)
    compileOnly(libs.androidx.appcompat)

    testImplementation(project(":markwon-test-span"))
    testImplementation(libs.commons.io)
    testImplementation(libs.androidx.appcompat)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockito.core)
}
