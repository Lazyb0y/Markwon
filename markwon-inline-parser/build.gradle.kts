plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.inlineparser"
}

dependencies {
    api(project(":markwon-core"))
    api(libs.androidx.annotation)
    api(libs.commonmark)

    testImplementation(libs.junit)
    testImplementation(libs.commonmarkTestUtil)
}
