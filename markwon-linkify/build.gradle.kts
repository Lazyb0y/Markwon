plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.linkify"
}

dependencies {
    // To use LinkifyCompat
    // note that this dependency must be added on a client side explicitly
    compileOnly(libs.androidx.core)

    api(project(":markwon-core"))
}
