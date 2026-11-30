plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.image.coil"
}

dependencies {
    api(project(":markwon-core"))

    // coil-core is the api dependency; the coil artifact with the singleton image loader is
    //  needed only for CoilImagesPlugin.create(Context)
    api(libs.coilCore)
    compileOnly(libs.coil)
}
