plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.image.picasso"
}

dependencies {
    api(project(":markwon-core"))
    api(libs.picasso)
}
