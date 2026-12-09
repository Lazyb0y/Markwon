plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.ext.tables"
}

dependencies {
    api(project(":markwon-core"))

    api(libs.commonmarkExtGfmTables)

    testImplementation(project(":markwon-html"))

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
