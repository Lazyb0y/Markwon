plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.image.glide"
}

dependencies {
    api(project(":markwon-core"))
    api(libs.glide)
}
