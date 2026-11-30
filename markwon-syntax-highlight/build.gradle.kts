plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.syntax"
}

dependencies {
    api(project(":markwon-core"))

    api(libs.prism4j)
}
