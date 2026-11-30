plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.recycler.table"
}

dependencies {
    api(project(":markwon-core"))
    api(project(":markwon-recycler"))
    api(project(":markwon-ext-tables"))

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockito.core)
}
