plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.test"
}

dependencies {
    api(libs.androidx.annotation)
    api(libs.ixjava)

    api(libs.junit)
}
