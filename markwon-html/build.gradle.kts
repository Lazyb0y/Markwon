plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.html"
}

dependencies {
    api(project(":markwon-core"))

    // add a compileOnly dependency, so if this artifact is present
    // we will try to obtain a SpanFactory for a Strikethrough node and use
    // it to be consistent with markdown (please note that we do not use markwon plugin
    // for that in case if different implementation is used)
    compileOnly(libs.commonmarkExtGfmStrikethrough)

    // on the test classpath, so tests cover StrikeHandler's lookup of the Markdown span
    testImplementation(libs.commonmarkExtGfmStrikethrough)
    testImplementation(libs.ixjava)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
