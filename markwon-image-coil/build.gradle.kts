plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.image.coil"
}

dependencies {
    api(project(":markwon-core"))

    // @since 4.5.1 declare `coil-base` as api dependency (would require users
    //  to have explicit coil dependency)
    api(libs.coilBase)
    compileOnly(libs.coil)
}
