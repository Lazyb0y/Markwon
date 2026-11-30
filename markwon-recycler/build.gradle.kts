plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.recycler"
}

dependencies {
    api(project(":markwon-core"))

    api(libs.androidx.recyclerview)
}
